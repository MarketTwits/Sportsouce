import Foundation
import ImageIO
import UniformTypeIdentifiers

struct SelectedFile {
    let data: Data
    let name: String
    let mime: String

    enum Failure: LocalizedError {
        case size(Int), unsupported, read
        var errorDescription: String? {
            switch self {
            case .size(let limit): return "Файл больше \(limit / 1024 / 1024) МБ"
            case .unsupported: return "Этот формат файла не поддерживается"
            case .read: return "Не удалось прочитать файл"
            }
        }
    }

    // Files opens documents in place. A provider can download, replace or move the
    // item before access is granted. Only read the URL supplied by the coordinator.
    static func readDocument(_ url: URL, maxBytes: Int, pdf: Bool, avatar: Bool) throws -> SelectedFile {
        guard url.isFileURL else { throw Failure.read }
        let scoped = url.startAccessingSecurityScopedResource()
        defer { if scoped { url.stopAccessingSecurityScopedResource() } }
        var error: NSError?
        var result: Result<SelectedFile, Error>?
        NSFileCoordinator().coordinate(readingItemAt: url, options: [], error: &error) { coordinated in
            result = Result { try read(coordinated, maxBytes: maxBytes, pdf: pdf, avatar: avatar) }
        }
        if let error { throw error }
        guard let result else { throw Failure.read }
        return try result.get()
    }

    // Photos supplies a private copy only for the lifetime of the provider callback.
    static func read(_ url: URL, maxBytes: Int, pdf: Bool, avatar: Bool) throws -> SelectedFile {
        guard url.isFileURL, maxBytes > 0, maxBytes < Int.max else { throw Failure.read }
        let metadata = try url.resourceValues(forKeys: [.isRegularFileKey, .isSymbolicLinkKey, .fileSizeKey])
        guard metadata.isRegularFile == true, metadata.isSymbolicLink == false else { throw Failure.read }
        if let size = metadata.fileSize, size > maxBytes {
            throw Failure.size(maxBytes)
        }
        let handle = try FileHandle(forReadingFrom: url)
        defer { try? handle.close() }
        var data = Data()
        while let chunk = try handle.read(upToCount: min(65536, maxBytes + 1 - data.count)), !chunk.isEmpty {
            data.append(chunk)
            if data.count > maxBytes { throw Failure.size(maxBytes) }
        }
        guard !data.isEmpty else { throw Failure.read }
        let cleanName = url.deletingPathExtension().lastPathComponent
            .components(separatedBy: CharacterSet.controlCharacters.union(CharacterSet(charactersIn: "\"/\\")))
            .joined(separator: "_").prefix(100)
        let base = cleanName.isEmpty ? "file" : String(cleanName)
        if pdf, !avatar, data.starts(with: "%PDF-".utf8),
           let provider = CGDataProvider(data: data as CFData),
           let document = CGPDFDocument(provider), document.isUnlocked,
           document.numberOfPages > 0, document.page(at: 1) != nil {
            return SelectedFile(data: data, name: base + ".pdf", mime: "application/pdf")
        }
        guard let source = CGImageSourceCreateWithData(data as CFData, nil), CGImageSourceGetCount(source) > 0,
              let identifier = CGImageSourceGetType(source),
              let type = UTType(identifier as String), type.conforms(to: .image),
              let attributes = CGImageSourceCopyPropertiesAtIndex(source, 0, nil) as? [CFString: Any],
              let w = attributes[kCGImagePropertyPixelWidth] as? Int,
              let h = attributes[kCGImagePropertyPixelHeight] as? Int,
              w > 0, h > 0, w <= 100_000_000 / h else { throw Failure.unsupported }

        if !avatar, [UTType.jpeg, .png, .webP].contains(type),
           let ext = type.preferredFilenameExtension, let mime = type.preferredMIMEType {
            // Metadata alone can be read from truncated images. Bound the decode probe.
            let probe: [CFString: Any] = [
                kCGImageSourceCreateThumbnailFromImageAlways: true,
                kCGImageSourceThumbnailMaxPixelSize: 64
            ]
            guard CGImageSourceCreateThumbnailAtIndex(source, 0, probe as CFDictionary) != nil,
                  CGImageSourceGetStatusAtIndex(source, 0) == .statusComplete else { throw Failure.read }
            return SelectedFile(data: data, name: base + "." + ext, mime: mime)
        }
        // Normalize EXIF orientation and bound the surface before handing the avatar to Krop.
        let options: [CFString: Any] = [
            kCGImageSourceCreateThumbnailFromImageAlways: true,
            kCGImageSourceCreateThumbnailWithTransform: true,
            kCGImageSourceThumbnailMaxPixelSize: avatar ? 2048 : 4096
        ]
        let output = NSMutableData()
        guard let image = CGImageSourceCreateThumbnailAtIndex(source, 0, options as CFDictionary),
              CGImageSourceGetStatusAtIndex(source, 0) == .statusComplete,
              let destination = CGImageDestinationCreateWithData(output, UTType.jpeg.identifier as CFString, 1, nil)
        else { throw Failure.read }
        CGImageDestinationAddImage(destination, image, [kCGImageDestinationLossyCompressionQuality: 0.9] as CFDictionary)
        guard CGImageDestinationFinalize(destination) else { throw Failure.read }
        guard output.length <= maxBytes else { throw Failure.size(maxBytes) }
        return SelectedFile(data: output as Data, name: base + ".jpg", mime: "image/jpeg")
    }
}
