import Foundation

// Only these fixed codes may be logged. Never expose a filesystem path or a Kotlin error.
enum StartupFailure: String, Error {
    case missingEnvironment, environmentMismatch, storageUnavailable, sceneCreation

    var message: String {
        switch self {
        case .missingEnvironment: return "В приложении не задано окружение. Проверьте конфигурацию сборки."
        case .environmentMismatch: return "Окружение приложения не совпадает с версией модуля. Проверьте сборку."
        case .storageUnavailable: return "Нет доступа к файлам приложения. Проверьте свободное место и откройте приложение снова."
        case .sceneCreation: return "Не удалось открыть приложение. Закройте его и попробуйте ещё раз."
        }
    }

    static func start<Scene>(
        environment: String?,
        compiledEnvironment: String,
        directory: (FileManager.SearchPathDirectory) throws -> String,
        create: (String, String, String) throws -> Scene?
    ) -> Result<Scene, StartupFailure> {
        guard let environment, !environment.isEmpty else { return .failure(.missingEnvironment) }
        guard ["dev", "prod"].contains(environment), environment == compiledEnvironment else {
            return .failure(.environmentMismatch)
        }
        guard let files = try? directory(.applicationSupportDirectory),
              let cache = try? directory(.cachesDirectory),
              !files.isEmpty, !cache.isEmpty, files != cache else {
            return .failure(.storageUnavailable)
        }
        guard let scene = try? create(environment, files, cache) else { return .failure(.sceneCreation) }
        return .success(scene)
    }
}
