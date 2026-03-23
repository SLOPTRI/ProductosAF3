package com.example.dualaf3;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.net.MailTo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

public class MainActivity extends AppCompatActivity implements ProductoAdapter.OnProductoListener {

    private DBManager dbManager;
    private ProductoAdapter productoAdapter;
    private EditText etProducto, etCantidad;
    private Button btnGuardar, btnXML;
    private RecyclerView rvProductos;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Instanciar elementos de la vista
        etProducto = findViewById(R.id.etProducto);
        etCantidad = findViewById(R.id.etCantidad);
        btnGuardar = findViewById(R.id.btnGuardar);
        btnXML = findViewById(R.id.btnXML);
        rvProductos = findViewById(R.id.rvProductos);

        // Instanciar DBManager y adaptador de productos
        dbManager = new DBManager(this);
        productoAdapter = new ProductoAdapter(this);

        // Configuración del RecyclerView
        rvProductos.setLayoutManager(new LinearLayoutManager(this));
        rvProductos.setAdapter(productoAdapter);

        // Configuración de los botones con sus funciones
        btnGuardar.setOnClickListener(v -> insertarProducto());
        btnXML.setOnClickListener(v -> exportarXML());

        // Cargar datos iniciales
        actualizarLista();
    }

    /*
    * Actualiza la lista de productos en el RecyclerView
    */
    private void actualizarLista() {
        List<Producto> productos = dbManager.mostrarProductos();
        if (productos != null) {
            productoAdapter.setProductos(productos);
        } else {
            productoAdapter.setProductos(new ArrayList<>());
        }
    }

    /*
     *  Funcion para exportar la base de datos con todos los productos actuales a un archivo xml
     *  que se almacenara en la carpeta descargas del dispositivo.
    */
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

    // Inserta producto en la base de datos
    public void insertarProducto(){
        String nombre = etProducto.getText().toString().trim();
        String cantidadStr = etCantidad.getText().toString().trim();

        if(nombre.isEmpty()){
            etProducto.setError("Campo vacío");
            return;
        }
        if(cantidadStr.isEmpty()){
            etCantidad.setError("Campo vacío");
            return;
        }

        int cantidad = Integer.parseInt(cantidadStr);
        dbManager.insertarProducto(nombre, cantidad);

        // Limpiar campos y refrescar lista
        etProducto.setText("");
        etCantidad.setText("");
        Toast.makeText(this, "Producto guardado", Toast.LENGTH_SHORT).show();

        actualizarLista();
    }

    @Override
    protected void onResume() {
        super.onResume();
        actualizarLista();
    }

    // Funciones de OnProductoListener para ver detalles del producto
    public void onProductoClick(Producto producto) {
        Intent intent = new Intent(this, DetailsProductoActivity.class);
        intent.putExtra("producto", producto);
        startActivity(intent);
    }

    // Funciones de OnProductoListener para eliminar producto
    public void onProductoLongClick(Producto producto) {
        dbManager.eliminarProducto(producto.getId());
        Toast.makeText(this, "Producto eliminado: " + producto.getNombre(), Toast.LENGTH_SHORT).show();
        actualizarLista();
    }
}
