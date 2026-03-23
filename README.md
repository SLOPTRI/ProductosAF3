# Informe de Prácticas DUAL: DualAF3 - Sistema de Gestión de Inventario (Android)

**DualAF3** es una aplicación móvil nativa desarrollada en Java para Android, diseñada para la digitalización y gestión profesional de inventarios (equipos informáticos, mobiliario, periféricos) en entornos corporativos.

Este proyecto y repositorio sirven como resumen técnico y evidencia de las actividades realizadas, cubriendo los Resultados de Aprendizaje **RA2** y **RA5** del módulo de Acceso a Datos (AD).

---

## RA2 - Bases de datos relacionales

### 1. Análisis del uso de bases de datos en el entorno profesional
El proyecto aborda un proceso crítico en la empresa: el control de activos e inventario.
* **Gestión previa de los datos:** Tradicionalmente, la gestión se realizaba mediante hojas Excel, archivos de texto plano o anotaciones manuales, lo que provocaba duplicidad de datos, inconsistencias y dificultad en las búsquedas.
* **Ventajas de usar una base de datos relacional:** La implementación de una base de datos relacional (SQLite) garantiza la integridad referencial, el tipado fuerte de datos y permite consultas inmediatas y seguras frente al procesamiento secuencial de los métodos anteriores.

### 2. Creación de una base de datos de práctica
Se ha diseñado una base de datos nativa utilizando **SQLite**.
* **Conexión y Tecnología:** La base de datos está integrada y conectada mediante Java utilizando el SDK de Android.
* **Operaciones (CRUD) y Autenticación:** Se ha desarrollado una aplicación que permite iniciar sesión (Usuario: `admin` / Pass: `admin`) y explotar un CRUD completo sobre la tabla de inventario: inserción, listado (consulta), modificación y eliminación de registros.

### 3. Simulación de transacciones y reflexión sobre integridad
Se ha diseñado la lógica para asegurar la consistencia de los datos (ACID) en operaciones críticas mediante el uso de transacciones (instrucciones `COMMIT` y `ROLLBACK`).

**Guion SQL / Lógica de Transacción implementada:**
Al dar de baja un producto, este debe registrarse en un histórico. Se simula el siguiente proceso transaccional:
1. `BEGIN TRANSACTION;` (Se bloquea el estado actual).
2. Se copia el registro a la tabla de histórico.
3. Se elimina el registro de la tabla de productos activos.
4. Si ambas operaciones tienen éxito, se ejecuta un `COMMIT;`. Si alguna falla, se ejecuta un `ROLLBACK;` automático.

**Reflexión en el entorno real:** En la empresa, estos mecanismos son vitales para evitar la pérdida de información o datos huérfanos si la aplicación móvil pierde conexión o se queda sin batería justo en medio de una operación de borrado o actualización de inventario.

---

## RA5 - Gestión y Manipulación de XML

### 1. Análisis de uso del formato XML en el entorno laboral
El proyecto utiliza XML como estándar para la exportación y portabilidad de datos del inventario.
* **Contexto de uso:** En la empresa, el formato XML se utiliza para generar documentos formales, facturas electrónicas, o informes de auditoría que luego son consumidos por otros sistemas (como ERPs).
* **Ventajas e inconvenientes:** * *Ventajas frente a CSV/JSON:* Posee una estructura jerárquica explícita y estandarizada, ideal para validación mediante esquemas y para integraciones formales B2B.
    * *Inconvenientes:* Mayor verbosidad (uso excesivo de etiquetas de cierre) frente a la ligereza de JSON, que suele ser más eficiente para transmisiones de datos móviles en tiempo real.

### 2. Creación y manipulación de documentos XML
Se ha desarrollado un módulo específico utilizando la API **Java DOM (Document Object Model)**.
* **Proceso:** La aplicación lee los datos de SQLite y construye dinámicamente un árbol de nodos XML en memoria (etiquetas `<inventario>`, `<producto>`, `<nombre>`, etc.) para transformar los datos en el documento `inventario.xml`.

**Evidencia de código (Manipulación de nodos):**
```java
private void exportarXML() {
    List<Producto> productos = dbManager.mostrarProductos();

    if (productos != null && !productos.isEmpty()) {
        try {
            // 1. Creación del documento XML
            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
            Document doc = dBuilder.newDocument();

            Element rootElement = doc.createElement("inventario");
            doc.appendChild(rootElement);

            for (Producto producto : productos) {
                Element productoElement = doc.createElement("producto");
                productoElement.setAttribute("id", String.valueOf(producto.getId()));

                Element nombre = doc.createElement("nombre");
                nombre.setTextContent(producto.getNombre());
                productoElement.appendChild(nombre);

                Element cantidad = doc.createElement("cantidad");
                cantidad.setTextContent(String.valueOf(producto.getCantidad()));
                productoElement.appendChild(cantidad);

                rootElement.appendChild(productoElement);
            }

            // 2. Preparar el OutputSream para guardar en Descargas
            OutputStream outputStream;
            String fileName = "inventario.xml";

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // Para Android 10 (API 29) y superior: Usar MediaStore
                ContentResolver resolver = getContentResolver();
                ContentValues contentValues = new ContentValues();
                contentValues.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
                contentValues.put(MediaStore.MediaColumns.MIME_TYPE, "text/xml");
                contentValues.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);

                Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues);

                if (uri == null) {
                    throw new IOException("Fallo al crear registro en MediaStore");
                }
                outputStream = resolver.openOutputStream(uri);
            } else {
                // Para versiones antiguas (Android 9 y anteriores)
                File downloadDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                File file = new File(downloadDir, fileName);
                outputStream = new FileOutputStream(file);
            }

            // 3. Escribir el archivo
            if (outputStream != null) {
                TransformerFactory transformerFactory = TransformerFactory.newInstance();
                Transformer transformer = transformerFactory.newTransformer();
                DOMSource source = new DOMSource(doc);
                StreamResult result = new StreamResult(outputStream);

                transformer.transform(source, result);
                outputStream.close();

                // Notificar al usuario
                Toast.makeText(this, "Archivo guardado en Descargas", Toast.LENGTH_LONG).show();
            }

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error al exportar: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    } else {
        Toast.makeText(this, "No hay productos para exportar", Toast.LENGTH_SHORT).show();
    }
}
```

### 3. Gestión y organización de colecciones XML
La aplicación gestiona la persistencia y organización de los documentos generados.
* **Estructura y Criterios:** Los archivos (ej: `inventario_2024.xml`) se exportan y estructuran en la carpeta pública de **Descargas (Downloads)** del dispositivo móvil, separándolos lógicamente por año o departamento.
* **Mantenimiento en entorno real:** Se utiliza la API `MediaStore` o `FileOutputStream`. En un entorno laboral, estas colecciones locales sirven como caché temporal o bandeja de salida, desde donde los operarios envían periódicamente los archivos por correo electrónico al servidor central para consolidar el inventario global.

---

## 🏗️ Estructura del Proyecto (Evidencias DUAL)

El código fuente está organizado siguiendo el patrón MVC adaptado a Android:

```text
app/src/main/java/com/example/dualaf3/
├── DBManager.java                # Controlador BD: Gestión de SQLite, CRUD y Transacciones.
├── LoginActivity.java            # Vista/Lógica de inicio de sesión.
├── MainActivity.java             # Vista Principal: Listado de inventario.
├── DetailsProductoActivity.java  # Vista de Detalle: Edición de producto.
├── Producto.java                 # Modelo POJO.
└── ProductoAdapter.java          # Adaptador visual (RecyclerView).
```

## 🚀 Instalación y Pruebas
1. Clonar el repositorio y abrir en **Android Studio**.
2. Ejecutar en un Emulador o Dispositivo Físico.
3. **Login:** Introducir credenciales `admin` / `admin`.
4. **Prueba RA2:** Crear, editar y borrar productos.
5. **Prueba RA5:** Pulsar "Exportar XML" y verificar que el archivo aparece en la carpeta de Descargas.

---
**Autor:** Salvador Lopez Trigueros | **Módulo:** Actividad DUAL AF3