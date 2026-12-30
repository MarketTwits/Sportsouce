package com.markettwits.sportsouce.shop.order.presentation.store

import com.markettwits.openOrderLink
import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import com.markettwits.IntentAction
import com.markettwits.core.errors.api.throwable.mapToSauceError
import com.markettwits.core.errors.api.throwable.mapToString
import com.markettwits.core_ui.items.event.EventContent
import com.markettwits.core_ui.items.event.consumed
import com.markettwits.core_ui.items.event.triggered
import com.markettwits.sportsouce.shop.cart.domain.ShopCartRepository
import com.markettwits.sportsouce.shop.cart.domain.ShopItemCart
import com.markettwits.sportsouce.shop.cart.domain.calculateTotalCost
import com.markettwits.sportsouce.shop.order.domain.ShopOrderRepository
import com.markettwits.sportsouce.shop.order.domain.model.ShopDeliveryType
import com.markettwits.sportsouce.shop.order.domain.model.ShopOrderPrice
import com.markettwits.sportsouce.shop.order.domain.model.ShopPaymentType
import com.markettwits.sportsouce.shop.order.domain.model.ShopRecipient
import com.markettwits.sportsouce.shop.order.domain.model.containsUnAvailableItems
import com.markettwits.sportsouce.shop.order.domain.model.getAvailableItems
import com.markettwits.sportsouce.shop.order.domain.model.getUrlAfterCreateOrder
import com.markettwits.sportsouce.shop.order.domain.model.isAvailableToCreateOrder
import com.markettwits.sportsouce.shop.order.domain.model.isValid
import com.markettwits.sportsouce.shop.order.presentation.store.ShopCreateOrderStore.Intent
import com.markettwits.sportsouce.shop.order.presentation.store.ShopCreateOrderStore.Label
import com.markettwits.sportsouce.shop.order.presentation.store.ShopCreateOrderStore.Message
import com.markettwits.sportsouce.shop.order.presentation.store.ShopCreateOrderStore.State
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

abstract class ShopCreateOrderExecutorHandler(
    private val orderRepository: ShopOrderRepository,
    private val cartRepository: ShopCartRepository,
    private val intentAction: IntentAction
) : CoroutineExecutor<Intent, Unit, State, Message, Label>() {

    protected fun onClickChangePaymentType(state: State, paymentType: ShopPaymentType) {
        dispatch(
            Message.UpdateOrderState(
                order = state.copy(paymentType = state.paymentType.copy(selectedOption = paymentType))
            )
        )
    }

    protected fun onClickChangeDeliveryType(state: State, deliveryType: ShopDeliveryType) {
        dispatch(
            Message.UpdateOrderState(
                order = state.copy(deliveryType = state.deliveryType.copy(selectedOption = deliveryType))
            )
        )
    }

    protected fun onClickUpdateRecipient(state: State.ShopRecipientState) {
        val recipient = state.mutableShopRecipient
        recipient.isValid().fold(
            onSuccess = {
                dispatch(
                    Message.UpdateShopRecipientState(
                        state.copy(
                            isExpanded = false,
                            isAvailable = true,
                            currentShopRecipient = recipient,
                            mutableShopRecipient = recipient,
                            message = ""
                        )
                    )
                )
            }, onFailure = {
                dispatch(
                    Message.UpdateShopRecipientState(
                        state.copy(
                            isAvailable = false,
                            message = it.mapToSauceError().mapToString()
                        )
                    )
                )
            }
        )
    }

    protected fun onClickChangeRecipientBottomSheetState(state: State.ShopRecipientState) {
        val currentRecipient = state.currentShopRecipient
        dispatch(
            Message.UpdateShopRecipientState(
                state.copy(
                    isExpanded = !state.isExpanded,
                    mutableShopRecipient = currentRecipient
                )
            )
        )
    }

    protected fun onChangeShopRecipientFields(
        state: State.ShopRecipientState,
        recipient: ShopRecipient
    ) {
        dispatch(
            Message.UpdateShopRecipientState(
                state.copy(mutableShopRecipient = recipient)
            )
        )
    }

    protected fun obtainShopOrderPrice(state: State) {
        val price = ShopOrderPrice(
            totalPrice = state.shopOrderResultItems
                .getAvailableItems()
                .sumOf { it.calculateTotalCost() },
            productCount = state.shopOrderResultItems
                .getAvailableItems()
                .sumOf { it.count },
            totalDiscount = calculateTotalDiscount(state.shopOrderResultItems.getAvailableItems())
        )
        dispatch(Message.UpdateOrderState(state.copy(shopOrderPrice = price)))
    }

    protected fun obtainCheckOrder(state: State, onGetPrice : () -> Unit) {
        scope.launch {
            dispatch(
                Message.UpdateCreateOrderStatus(
                    State.ShopCreateOrderButtonState(isLoading = true, isAvailable = false, message = "")
                )
            )
            orderRepository.checkOrder(state.shopOrderItems).fold(
                onSuccess = {
                    if (it.containsUnAvailableItems())
                        dispatch(Message.UpdateMessage(
                            triggered(
                                EventContent(
                                success = false,
                                message = "Некоторые товары не доступны для заказа " +
                                        "\n стоимость заказа была обновлена"
                            ))
                        ))
                    val isAvailable = it.isAvailableToCreateOrder()
                    dispatch(
                        Message.UpdateCreateOrderStatus(
                            State.ShopCreateOrderButtonState(
                                isLoading = false,
                                isAvailable = isAvailable,
                                message = if (isAvailable) "Оформить" else "Заказ не доступен"
                            )
                        )
                    )
                    dispatch(Message.UpdateShopOrderResultItems(it))
                    onGetPrice()
                },
                onFailure = {
                    dispatch(
                        Message.UpdateCreateOrderStatus(
                            State.ShopCreateOrderButtonState(
                                isLoading = false,
                                isAvailable = false,
                                message = "Заказ не доступен"
                            )
                        )
                    )
                    dispatch(
                        Message.UpdateMessage(
                            triggered(
                                EventContent(
                                    success = false,
                                    message = it.mapToSauceError().mapToString()
                                )
                            )
                        )
                    )
                    onGetPrice()
                }
            )
        }

    }

    private var createdOrderUrl: String? = null
    private var cartUpdateFailed = false

    private suspend fun openCreatedOrder(url: String, state: State) {
        val opened = intentAction.openOrderLink(url)
        currentCoroutineContext().ensureActive()
        dispatch(Message.UpdateCreateOrderStatus(state.shopCreateOrderState.copy(
            isLoading = false,
            isAvailable = !opened,
            message = if (opened) "Заказ оформлен" else "Открыть заказ",
        )))
        val message = buildString {
            append("Заказ оформлен.")
            if (!opened) append(" Не удалось открыть страницу заказа.")
            if (cartUpdateFailed) append(" Не удалось обновить корзину. Проверьте её перед следующим заказом.")
        }
        dispatch(Message.UpdateMessage(triggered(EventContent(success = opened && !cartUpdateFailed, message = message))))
    }

    protected fun onClickCreateOrder(state: State) {
        if (state.shopCreateOrderState.isLoading || !state.shopCreateOrderState.isAvailable) return
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            dispatch(
                Message.UpdateCreateOrderStatus(
                    state.shopCreateOrderState.copy(
                        isLoading = true
                    )
                )
            )
            createdOrderUrl?.let {
                openCreatedOrder(it, state)
                return@launch
            }
            orderRepository.createOrder(
                deliveryType = state.deliveryType.selectedOption,
                paymentType = state.paymentType.selectedOption,
                shopItems = state.shopOrderResultItems.getAvailableItems(),
                recipient = state.shopRecipientState.currentShopRecipient
            ).fold(
                onSuccess = {
                    if (it.order == null) {
                        dispatch(Message.UpdateCreateOrderStatus(state.shopCreateOrderState.copy(isLoading = false)))
                        dispatch(Message.UpdateMessage(triggered(EventContent(false, "Не удалось создать заказ"))))
                        return@launch
                    }
                    val url = it.getUrlAfterCreateOrder()
                    createdOrderUrl = url
                    try {
                        cartRepository.removePurchased(state.shopOrderResultItems.getAvailableItems())
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        // The server already created the order. Never submit it twice.
                        cartUpdateFailed = true
                    }
                    currentCoroutineContext().ensureActive()
                    openCreatedOrder(url, state)
                },
                onFailure = {
                    dispatch(
                        Message.UpdateCreateOrderStatus(
                            state.shopCreateOrderState.copy(isLoading = false, isAvailable = true)
                        )
                    )
                    dispatch(
                        Message.UpdateMessage(
                            triggered(
                                EventContent(
                                    success = false,
                                    message = it.mapToSauceError().mapToString()
                                )
                            )
                        )
                    )
                }
            )
        }
    }

    protected fun onConsumedCreateOrderMessage(state: ShopCreateOrderStore.State) {
        dispatch(
            Message.UpdateOrderState(
                state.copy(message = consumed())
            )
        )
    }

    /**
     * Fetch shopRecipient from auth user, use single in first launch
     */
    protected fun obtainShopRecipient(state: State) {
        scope.launch {
            val shopRecipient = orderRepository.getUserInfo()
            dispatch(
                Message.UpdateShopRecipientState(
                    state.shopRecipientState.copy(
                        mutableShopRecipient = shopRecipient,
                        currentShopRecipient = shopRecipient
                    )
                )
            )
        }
    }

    private fun calculateTotalDiscount(cart: List<ShopItemCart>): Int {
        var totalDiscount = 0
        for (item in cart) {
            if (item.numberPreviousPrice != null && item.numberPreviousPrice!! > item.numberPrice) {
                val discountPerItem = item.numberPreviousPrice!! - item.numberPrice
                totalDiscount += discountPerItem * item.count
            }
        }
        return if (totalDiscount <= 0) 0 else totalDiscount
    }
}

