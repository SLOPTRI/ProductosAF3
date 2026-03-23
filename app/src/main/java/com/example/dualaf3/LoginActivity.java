package com.example.dualaf3;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class LoginActivity extends AppCompatActivity {

    private EditText etUsuario, etPass;
    private Button btnLogin;
    private DBManager dbManager = new DBManager(this);


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);
        dbManager.insertarUsuario("admin","admin");

        etUsuario = findViewById(R.id.etUsuario);
        etPass = findViewById(R.id.etPass);
        btnLogin = findViewById(R.id.btnLogin);

        btnLogin.setOnClickListener(v -> loginUser());

        compruebaLogin();
    }

    public void loginUser(){
        String user = etUsuario.getText().toString().trim();
        String pass = etPass.getText().toString().trim();

        if(user.isEmpty()){
            etUsuario.setError("Campo vacío");
            return;
        }
        if(pass.isEmpty()){
            etPass.setError("Campo vacío");
            return;
        }

        if(user.equals(dbManager.getUser()[0]) && pass.equals(dbManager.getUser()[1])){
            dbManager.loggerUser(user);
            abreMain();
        }
    }

    public void abreMain(){
        Intent intent = new Intent(this, MainActivity.class);
        startActivity(intent);
    }

    public void compruebaLogin(){
        if(dbManager.isLogged()){
            abreMain();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        compruebaLogin();
    }
}