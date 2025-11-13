package com.example.firebaseupload.controller;

import com.example.firebaseupload.dto.FileUploadResponse;
import com.example.firebaseupload.service.FirebaseStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/v1/files")
public class FileUploadController {

    private static final Logger logger = LoggerFactory.getLogger(FileUploadController.class);

    @Autowired
    private FirebaseStorageService firebaseStorageService;

    /**
     * Endpoint para subir múltiples archivos a Firebase Storage
     *
     * @param files      Lista de archivos a subir
     * @param folderName Nombre de la carpeta donde se guardarán los archivos (opcional)
     * @return FileUploadResponse con los IDs de Firebase y URLs de descarga
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FileUploadResponse> uploadFiles(
            @RequestPart("files") MultipartFile[] files,
            @RequestParam(value = "folderName", required = false, defaultValue = "uploads") String folderName) {

        logger.info("Received request to upload {} files to folder: {}", files.length, folderName);

        List<MultipartFile> fileList = Arrays.asList(files);
        FileUploadResponse response = firebaseStorageService.uploadFiles(fileList, folderName);

        logger.info("Successfully uploaded {} files", files.length);

        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Endpoint para subir un solo archivo a Firebase Storage
     *
     * @param file       Archivo a subir
     * @param folderName Nombre de la carpeta donde se guardará el archivo (opcional)
     * @return FileUploadResponse con el ID de Firebase y URL de descarga
     */
    @PostMapping(value = "/upload-single", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FileUploadResponse> uploadSingleFile(
            @RequestPart("file") MultipartFile file,
            @RequestParam(value = "folderName", required = false, defaultValue = "uploads") String folderName) {

        logger.info("Received request to upload single file: {} to folder: {}", file.getOriginalFilename(), folderName);

        List<MultipartFile> fileList = Arrays.asList(file);
        FileUploadResponse response = firebaseStorageService.uploadFiles(fileList, folderName);

        logger.info("Successfully uploaded file: {}", file.getOriginalFilename());

        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Endpoint para eliminar un archivo de Firebase Storage
     *
     * @param fileName Nombre del archivo en Firebase Storage
     * @return Mensaje de confirmación
     */
    @DeleteMapping("/delete/{fileName}")
    public ResponseEntity<String> deleteFile(@PathVariable String fileName) {
        logger.info("Received request to delete file: {}", fileName);

        boolean deleted = firebaseStorageService.deleteFile(fileName);

        if (deleted) {
            return new ResponseEntity<>("File deleted successfully", HttpStatus.OK);
        } else {
            return new ResponseEntity<>("File not found", HttpStatus.NOT_FOUND);
        }
    }

    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    public ResponseEntity<String> healthCheck() {
        return new ResponseEntity<>("Firebase Upload Service is running", HttpStatus.OK);
    }
}
