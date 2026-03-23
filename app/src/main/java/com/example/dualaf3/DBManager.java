package com.example.dualaf3;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DBManager extends SQLiteOpenHelper {

    private static final String DB_NAME = "af3.db";
    private static final int DB_VERSION = 4;

    private static final String TABLA_PRODUCTO = "producto";
    private static final String TABLA_USUARIO = "usuario";
    private static final String TABLA_HISTORICO = "historico";

    // --- TABLAS ---

    private static final String CREATE_TABLA_USUARIO = "CREATE TABLE " + TABLA_USUARIO +
            "(id INTEGER PRIMARY KEY AUTOINCREMENT, " +
            "nombre TEXT NOT NULL, " +
            "password TEXT NOT NULL, " +
            "logged INTEGER NOT NULL)";

    private static final String CREATE_TABLA_PRODUCTO = "CREATE TABLE " + TABLA_PRODUCTO +
            "(id INTEGER PRIMARY KEY AUTOINCREMENT, " +
            "nombre TEXT NOT NULL, " +
            "cantidad INTEGER NOT NULL)";

    private static final String CREATE_TABLA_HISTORICO = "CREATE TABLE " + TABLA_HISTORICO +
            "(id INTEGER PRIMARY KEY AUTOINCREMENT, " +
            "nombre_producto TEXT NOT NULL, " +
            "cantidad_producto INTEGER NOT NULL, " +
            "fecha_baja TEXT NOT NULL)";

    public DBManager(@Nullable Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLA_PRODUCTO);
        db.execSQL(CREATE_TABLA_USUARIO);
        db.execSQL(CREATE_TABLA_HISTORICO);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLA_PRODUCTO);
        db.execSQL("DROP TABLE IF EXISTS " + TABLA_USUARIO);
        db.execSQL("DROP TABLE IF EXISTS " + TABLA_HISTORICO);
        onCreate(db);
    }

    // --- MÉTODOS DE USUARIO ---

    // --- INSERTA UN USUARIO EN LA BASE DE DATOS. ---
    public void insertarUsuario(String name, String pass) {
        SQLiteDatabase db = this.getWritableDatabase();

        // Verificación simple para no duplicar si ya existe lógica de verificación
        Cursor c = db.rawQuery("SELECT * FROM " + TABLA_USUARIO, null);
        if (c.getCount() > 0) {
            c.close();
            return;
        }
        c.close();

        ContentValues values = new ContentValues();
        values.put("nombre", name);
        values.put("password", pass);
        values.put("logged", 0);

        db.insert(TABLA_USUARIO, null, values);
        db.close();
    }

    // --- LOGUEA UN USUARIO. ---
    public void loggerUser(String name){
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("logged", 1);
        db.update(TABLA_USUARIO, values, "nombre = ?", new String[]{name});
        db.close();
    }

    // --- DEVUELVE EL NOMBRE Y LA CONTRASEÑA DEL USUARIO. ---
    public String[] getUser() {
        SQLiteDatabase db = this.getReadableDatabase();
        String[] user = new String[2];
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLA_USUARIO + " LIMIT 1", null);
        if (cursor.moveToFirst()) {
            user[0] = cursor.getString(1); // nombre
            user[1] = cursor.getString(2); // pass
        } else {
            user = null; // Si no hay usuario, devolvemos null
        }
        cursor.close();
        return user;
    }

    // --- DEVUELVE TRUE SI EL USUARIO ESTÁ LOGUEADO. ---
    public boolean isLogged() {
        SQLiteDatabase db = this.getReadableDatabase();
        boolean logged = false;
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLA_USUARIO, null);
        if (cursor.moveToFirst()) {
            // El índice 3 corresponde a la columna 'logged'
            if(cursor.getInt(3) == 1){
                logged = true;
            }
        }
        cursor.close();
        return logged;
    }

    // --- MÉTODOS DE PRODUCTO ---

    // --- INSERTA UN PRODUCTO EN LA BASE DE DATOS. ---
    public void insertarProducto(String name, int cant){
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("nombre", name);
        values.put("cantidad", cant);
        db.insert(TABLA_PRODUCTO, null, values);
        db.close();
    }

    // --- TRANSACCIÓN: ELIMINAR Y ARCHIVAR EN HISTÓRICO ---
    public void eliminarProducto(int id) {
        SQLiteDatabase db = this.getWritableDatabase();

        // 1. Iniciar Transacción
        db.beginTransaction();

        Cursor cursor = null;
        try {
            // PASO A: Obtener datos del producto ANTES de borrarlo
            cursor = db.rawQuery("SELECT nombre, cantidad FROM " + TABLA_PRODUCTO + " WHERE id = ?", new String[]{String.valueOf(id)});

            if (cursor.moveToFirst()) {
                String nombreProd = cursor.getString(0);
                int cantidadProd = cursor.getInt(1);

                // PASO B: Insertar en la tabla HISTORICO
                ContentValues valuesHist = new ContentValues();
                valuesHist.put("nombre_producto", nombreProd);
                valuesHist.put("cantidad_producto", cantidadProd);

                // Obtenemos la fecha actual
                String fechaActual = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
                valuesHist.put("fecha_baja", fechaActual);

                long resultadoHist = db.insert(TABLA_HISTORICO, null, valuesHist);

                if (resultadoHist == -1) {
                    throw new Exception("Error al guardar en histórico");
                }

                // PASO C: Eliminar de la tabla PRODUCTO
                int filasBorradas = db.delete(TABLA_PRODUCTO, "id = ?", new String[]{String.valueOf(id)});

                if (filasBorradas > 0) {
                    // Si todo salió bien (se guardó en histórico y se borró el original)
                    // Confirmamos la transacción (COMMIT)
                    db.setTransactionSuccessful();
                }
            }

        } catch (Exception e) {
            e.printStackTrace();

        } finally {
            if (cursor != null) cursor.close();

            // Finalizar transacción (ejecuta Commit o Rollback dependiendo si se ha ejecutado db.setTransactionSuccessful() o no)
            db.endTransaction();
            db.close();
        }
    }

    // --- ACTUALIZA UN PRODUCTO EN LA BASE DE DATOS ---
    public void actualizarProducto(int id, String name, int cant){
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("nombre", name);
        values.put("cantidad", cant);
        db.update(TABLA_PRODUCTO, values, "id = ?", new String[]{String.valueOf(id)});
        db.close();
    }

    // --- DEVUELVE UNA LISTA CON TODOS LOS PRODUCTOS DE LA BASE DE DATOS. ---
    public List<Producto> mostrarProductos(){
        SQLiteDatabase db = this.getReadableDatabase();
        List<Producto> productos = new ArrayList<>();
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLA_PRODUCTO, null);

        if(cursor.moveToFirst()){
            do{
                int id = cursor.getInt(0);
                String name = cursor.getString(1);
                int cant = cursor.getInt(2);

                Producto producto = new Producto(id, name, cant);
                productos.add(producto);
            }while(cursor.moveToNext());
        } else {
            cursor.close();
            return null;
        }
        cursor.close();
        return productos;
    }

}