# Firebase Upload Microservice

Microservicio desarrollado con Java 11 y Spring Boot para subir archivos a Firebase Storage.

## Características

- Subida de archivos múltiples a Firebase Storage
- Generación automática de IDs únicos para cada archivo
- URLs de descarga firmadas con validez de 7 días
- Organización de archivos por carpetas
- Manejo de errores personalizado
- Validación de tamaño de archivos (hasta 50MB por archivo)

## Requisitos Previos

- Java 11 o superior
- Maven 3.6+
- Cuenta de Firebase con Storage habilitado
- Archivo de credenciales de Firebase (service account JSON)

## Configuración

### 1. Configurar Firebase

1. Ve a [Firebase Console](https://console.firebase.google.com/)
2. Crea un nuevo proyecto o selecciona uno existente
3. Ve a **Project Settings** > **Service Accounts**
4. Haz clic en **Generate New Private Key**
5. Guarda el archivo JSON descargado como `firebase-service-account.json` en `src/main/resources/`

### 2. Configurar application.properties

Edita el archivo `src/main/resources/application.properties`:

```properties
# Reemplaza con el nombre de tu bucket de Firebase
firebase.storage.bucket=tu-proyecto-firebase.appspot.com
```

### 3. Instalar Dependencias

```bash
mvn clean install
```

## Ejecución

### Ejecutar la aplicación

```bash
mvn spring-boot:run
```

La aplicación se ejecutará en `http://localhost:8080`

### Compilar JAR

```bash
mvn clean package
java -jar target/firebase-upload-1.0.0.jar
```

## Endpoints de la API

### 1. Subir Múltiples Archivos

**POST** `/api/v1/files/upload`

**Content-Type:** `multipart/form-data`

**Parámetros:**
- `files` (MultipartFile[]): Archivos a subir (requerido)
- `folderName` (String): Nombre de la carpeta donde guardar los archivos (opcional, default: "uploads")

**Ejemplo con cURL:**

```bash
curl -X POST http://localhost:8080/api/v1/files/upload \
  -F "files=@/ruta/al/archivo1.pdf" \
  -F "files=@/ruta/al/archivo2.jpg" \
  -F "folderName=documentos"
```

**Ejemplo con Postman:**
1. Selecciona método POST
2. URL: `http://localhost:8080/api/v1/files/upload`
3. En la pestaña "Body", selecciona "form-data"
4. Agrega key `files` de tipo "File" y selecciona los archivos
5. Agrega key `folderName` de tipo "Text" con el valor "documentos"

**Respuesta exitosa:**

```json
{
  "success": true,
  "message": "Files uploaded successfully",
  "files": [
    {
      "firebaseId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
      "fileName": "archivo1.pdf",
      "downloadUrl": "https://storage.googleapis.com/...",
      "size": 102400,
      "contentType": "application/pdf"
    },
    {
      "firebaseId": "b2c3d4e5-f6a7-8901-bcde-f12345678901",
      "fileName": "archivo2.jpg",
      "downloadUrl": "https://storage.googleapis.com/...",
      "size": 204800,
      "contentType": "image/jpeg"
    }
  ]
}
```

### 2. Subir Un Solo Archivo

**POST** `/api/v1/files/upload-single`

**Content-Type:** `multipart/form-data`

**Parámetros:**
- `file` (MultipartFile): Archivo a subir (requerido)
- `folderName` (String): Nombre de la carpeta (opcional, default: "uploads")

**Ejemplo con cURL:**

```bash
curl -X POST http://localhost:8080/api/v1/files/upload-single \
  -F "file=@/ruta/al/archivo.pdf" \
  -F "folderName=documentos"
```

### 3. Eliminar Archivo

**DELETE** `/api/v1/files/delete/{fileName}`

**Ejemplo con cURL:**

```bash
curl -X DELETE http://localhost:8080/api/v1/files/delete/uploads/a1b2c3d4-e5f6-7890-abcd-ef1234567890_archivo.pdf
```

### 4. Health Check

**GET** `/api/v1/files/health`

**Ejemplo con cURL:**

```bash
curl http://localhost:8080/api/v1/files/health
```

## Estructura del Proyecto

```
firebase-upload/
├── src/
│   ├── main/
│   │   ├── java/com/example/firebaseupload/
│   │   │   ├── config/
│   │   │   │   └── FirebaseConfig.java
│   │   │   ├── controller/
│   │   │   │   └── FileUploadController.java
│   │   │   ├── dto/
│   │   │   │   ├── ErrorResponse.java
│   │   │   │   └── FileUploadResponse.java
│   │   │   ├── exception/
│   │   │   │   ├── FileUploadException.java
│   │   │   │   └── GlobalExceptionHandler.java
│   │   │   ├── service/
│   │   │   │   └── FirebaseStorageService.java
│   │   │   └── FirebaseUploadApplication.java
│   │   └── resources/
│   │       ├── application.properties
│   │       └── firebase-service-account.json (no incluido en git)
│   └── test/
├── pom.xml
└── README.md
```

## Detalles de Implementación

### IDs de Firebase Storage

Cada archivo subido recibe un ID único generado con `UUID.randomUUID()`. Este ID se incluye en el nombre del archivo almacenado en Firebase Storage con el formato:

```
{folderName}/{firebaseId}_{nombreOriginal}
```

Ejemplo: `documentos/a1b2c3d4-e5f6-7890-abcd-ef1234567890_factura.pdf`

### URLs de Descarga

Las URLs de descarga son URLs firmadas que tienen una validez de 7 días. Después de este período, la URL expirará y se deberá generar una nueva.

### Límites de Tamaño

- Tamaño máximo por archivo: 50MB
- Tamaño máximo de request: 100MB

Estos límites se pueden modificar en `application.properties`.

## Manejo de Errores

La API devuelve respuestas de error en formato JSON:

```json
{
  "success": false,
  "message": "Error uploading file",
  "error": "Descripción del error",
  "timestamp": "2025-11-13T10:30:00",
  "path": "/api/v1/files/upload"
}
```

### Códigos de Estado HTTP

- `200 OK`: Operación exitosa
- `400 BAD REQUEST`: Parámetros inválidos
- `413 PAYLOAD TOO LARGE`: Archivo excede el tamaño máximo
- `500 INTERNAL SERVER ERROR`: Error del servidor

## Seguridad

**IMPORTANTE:**
- Nunca subas el archivo `firebase-service-account.json` a repositorios públicos
- Este archivo contiene credenciales sensibles de tu proyecto Firebase
- Asegúrate de que esté incluido en `.gitignore`

## Tecnologías Utilizadas

- Java 11
- Spring Boot 2.7.18
- Firebase Admin SDK 9.2.0
- Google Cloud Storage 2.26.1
- Lombok
- Maven

## Licencia

Este proyecto es de código abierto y está disponible bajo la licencia MIT.
