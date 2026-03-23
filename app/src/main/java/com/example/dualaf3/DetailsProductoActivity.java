package com.example.dualaf3;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class DetailsProductoActivity extends AppCompatActivity {

    private DBManager dbManager;
    private TextView tvNombre, tvCantidad;
    private EditText etNombreProducto, etCantidad;
    private Button btnGuardar;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.item_producto_details);

        // Intanciar DBManager y elementos de la vista
        dbManager = new DBManager(this);
        tvNombre = findViewById(R.id.tvNombre);
        tvCantidad = findViewById(R.id.tvCantidad);
        etNombreProducto = findViewById(R.id.etNombreProducto);
        etCantidad = findViewById(R.id.etCantidad);
        btnGuardar = findViewById(R.id.btnGuardar);

        // Obtener el producto de la actividad anterior
        Producto producto = (Producto) getIntent().getSerializableExtra("producto");

        // Mostrar los datos del producto en los campos de texto
        tvNombre.setText(producto.getNombre());
        tvCantidad.setText(String.valueOf(producto.getCantidad()));
        etNombreProducto.setText(producto.getNombre());
        etCantidad.setText(String.valueOf(producto.getCantidad()));

        btnGuardar.setOnClickListener(v -> {
            String nombre = etNombreProducto.getText().toString().trim();
            String cantidadStr = etCantidad.getText().toString().trim();

            if (nombre.isEmpty()) {
                etNombreProducto.setError("Campo vacío");
                return;
            }
            if (cantidadStr.isEmpty()) {
                etCantidad.setError("Campo vacío");
                return;
            }

            int cantidad = Integer.parseInt(cantidadStr);
            dbManager.actualizarProducto(producto.getId(), nombre, cantidad);
            finish();
        });
    }
}