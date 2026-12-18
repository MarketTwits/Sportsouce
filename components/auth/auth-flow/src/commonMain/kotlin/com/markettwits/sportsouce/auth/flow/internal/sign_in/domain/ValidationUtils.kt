package com.markettwits.sportsouce.auth.flow.internal.sign_in.domain

object ValidationUtils {

    private val emailRegex = Regex(
        """[a-zA-Z0-9_%+-]+(?:\.[a-zA-Z0-9_%+-]+)*@(?:[a-zA-Z0-9](?:[a-zA-Z0-9-]*[a-zA-Z0-9])?\.)+[a-zA-Z]{2,}"""
    )
    private val phonePattern = Regex("""(?:(?:\+?7|8)[ -]*)?(?:\([0-9]{3}\)|[0-9]{3})[ -]*[0-9]{3}[ -]*[0-9]{2}[ -]*[0-9]{2}""")
    private val phoneCharacters = Regex("""\+?[0-9() -]+""")

    fun detectInputType(input: String): InputType = when {
        '@' in input -> InputType.EMAIL
        phoneCharacters.matches(input.trim()) -> InputType.PHONE
        else -> InputType.UNKNOWN
    }

    fun validateEmail(email: String): ValidationResult =
        if (emailRegex.matches(email.trim())) ValidationResult(true)
        else ValidationResult(false, "Введите почту в формате name@example.ru")

    fun validatePhone(phone: String): ValidationResult =
        if (phonePattern.matches(phone.trim())) ValidationResult(true)
        else ValidationResult(false, "Проверьте номер телефона")

    fun validatePassword(password: String): ValidationResult =
        if (password.isBlank()) ValidationResult(false, "Введите пароль") else ValidationResult(true)

    fun formatPhoneForApi(phone: String): String {
        require(validatePhone(phone).isValid)
        return "7" + phone.filter(Char::isDigit).takeLast(10)
    }

    /**
     * Validates input based on detected type
     */
    fun validateInput(input: String, inputType: InputType): ValidationResult {
        return when (inputType) {
            InputType.EMAIL -> validateEmail(input)
            InputType.PHONE -> validatePhone(input)
            InputType.UNKNOWN -> {
                if (input.isBlank()) {
                    ValidationResult(false, "Введите телефон или почту")
                } else {
                    ValidationResult(false, "Проверьте телефон или почту")
                }
            }
        }
    }
}
