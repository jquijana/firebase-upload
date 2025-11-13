package com.example.firebaseupload.service;

import com.example.firebaseupload.dto.FileUploadResponse;
import com.example.firebaseupload.exception.FileUploadException;
import com.google.cloud.storage.Blob;
import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.Storage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class FirebaseStorageService {

    private static final Logger logger = LoggerFactory.getLogger(FirebaseStorageService.class);

    @Autowired
    private Storage storage;

    @Value("${firebase.storage.bucket}")
    private String bucketName;

    /**
     * Sube múltiples archivos a Firebase Storage
     *
     * @param files  Lista de archivos a subir
     * @param folder Nombre de la carpeta donde se guardarán los archivos
     * @return FileUploadResponse con información de los archivos subidos
     */
    public FileUploadResponse uploadFiles(List<MultipartFile> files, String folder) {
        if (files == null || files.isEmpty()) {
            throw new IllegalArgumentException("No files provided for upload");
        }

        List<FileUploadResponse.FileInfo> uploadedFiles = new ArrayList<>();

        for (MultipartFile file : files) {
            try {
                FileUploadResponse.FileInfo fileInfo = uploadSingleFile(file, folder);
                uploadedFiles.add(fileInfo);
            } catch (Exception e) {
                logger.error("Error uploading file {}: {}", file.getOriginalFilename(), e.getMessage(), e);
                throw new FileUploadException("Failed to upload file: " + file.getOriginalFilename(), e);
            }
        }

        return FileUploadResponse.builder()
                .success(true)
                .message("Files uploaded successfully")
                .files(uploadedFiles)
                .build();
    }

    /**
     * Sube un archivo individual a Firebase Storage
     *
     * @param file   Archivo a subir
     * @param folder Carpeta de destino
     * @return FileInfo con los detalles del archivo subido
     */
    private FileUploadResponse.FileInfo uploadSingleFile(MultipartFile file, String folder) throws IOException {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Cannot upload empty file");
        }

        String originalFilename = file.getOriginalFilename();
        String firebaseId = UUID.randomUUID().toString();

        // Construir el path del archivo en Firebase Storage
        String fileName = folder != null && !folder.isEmpty()
                ? folder + "/" + firebaseId + "_" + originalFilename
                : firebaseId + "_" + originalFilename;

        logger.info("Uploading file {} to Firebase Storage with ID: {}", originalFilename, firebaseId);

        // Crear BlobId y BlobInfo
        BlobId blobId = BlobId.of(bucketName, fileName);
        BlobInfo blobInfo = BlobInfo.newBuilder(blobId)
                .setContentType(file.getContentType())
                .build();

        // Subir el archivo a Firebase Storage
        Blob blob = storage.create(blobInfo, file.getBytes());

        // Generar URL de descarga firmada (válida por 7 días)
        String downloadUrl = blob.signUrl(7, TimeUnit.DAYS).toString();

        logger.info("File uploaded successfully. Firebase ID: {}, Download URL generated", firebaseId);

        return FileUploadResponse.FileInfo.builder()
                .firebaseId(firebaseId)
                .fileName(originalFilename)
                .downloadUrl(downloadUrl)
                .size(file.getSize())
                .contentType(file.getContentType())
                .build();
    }

    /**
     * Elimina un archivo de Firebase Storage
     *
     * @param fileName Nombre del archivo en Firebase Storage
     * @return true si se eliminó correctamente
     */
    public boolean deleteFile(String fileName) {
        try {
            BlobId blobId = BlobId.of(bucketName, fileName);
            boolean deleted = storage.delete(blobId);

            if (deleted) {
                logger.info("File deleted successfully: {}", fileName);
            } else {
                logger.warn("File not found: {}", fileName);
            }

            return deleted;
        } catch (Exception e) {
            logger.error("Error deleting file {}: {}", fileName, e.getMessage(), e);
            throw new FileUploadException("Failed to delete file: " + fileName, e);
        }
    }
}
