package com.example.ac1;

import android.app.AlertDialog;
import android.database.Cursor;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    EditText edtNome, edtTelefone, edtEmail, edtCidade;
    Spinner spCategoria, spFiltroCategoria;
    CheckBox chkFavorito, chkSomenteFavoritos;
    Button btnSalvar;
    ListView listViewContatos;

    BancoHelper bancoHelper;
    ArrayAdapter<String> adapter;
    ArrayList<String> listaContatos;
    ArrayList<Integer> listaIds;

    int contatoIdAtual = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        edtNome = findViewById(R.id.edtNome);
        edtTelefone = findViewById(R.id.edtTelefone);
        edtEmail = findViewById(R.id.edtEmail);
        edtCidade = findViewById(R.id.edtCidade);
        spCategoria = findViewById(R.id.spCategoria);
        spFiltroCategoria = findViewById(R.id.spFiltroCategoria);
        chkFavorito = findViewById(R.id.chkFavorito);
        chkSomenteFavoritos = findViewById(R.id.chkSomenteFavoritos);
        btnSalvar = findViewById(R.id.btnSalvar);
        listViewContatos = findViewById(R.id.listViewContatos);

        bancoHelper = new BancoHelper(this);

        String[] categorias = {"Família", "Amigos", "Trabalho", "Outros"};
        ArrayAdapter<String> adapterCategoria = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, categorias);
        adapterCategoria.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCategoria.setAdapter(adapterCategoria);

        String[] filtroCategorias = {"Todos", "Família", "Amigos", "Trabalho", "Outros"};
        ArrayAdapter<String> adapterFiltro = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, filtroCategorias);
        adapterFiltro.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spFiltroCategoria.setAdapter(adapterFiltro);

        btnSalvar.setOnClickListener(v -> {
            String nome = edtNome.getText().toString().trim();
            String telefone = edtTelefone.getText().toString().trim();
            String email = edtEmail.getText().toString().trim();
            String categoria = spCategoria.getSelectedItem().toString();
            String cidade = edtCidade.getText().toString().trim();
            boolean favorito = chkFavorito.isChecked();

            if (nome.isEmpty()) {
                Toast.makeText(this, "O nome não pode estar vazio!", Toast.LENGTH_SHORT).show();
                return;
            }

            if (telefone.isEmpty()) {
                Toast.makeText(this, "O telefone não pode estar vazio!", Toast.LENGTH_SHORT).show();
                return;
            }

            if (email.isEmpty()) {
                Toast.makeText(this, "O e-mail não pode estar vazio!", Toast.LENGTH_SHORT).show();
                return;
            }

            if (contatoIdAtual == -1) {
                long resultado = bancoHelper.inserirContato(nome, telefone, email, categoria, cidade, favorito);
                if (resultado != -1) {
                    Toast.makeText(this, "Contato salvo!", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Erro ao salvar contato!", Toast.LENGTH_SHORT).show();
                }
            } else {
                int resultado = bancoHelper.atualizarContato(contatoIdAtual, nome, telefone, email, categoria, cidade, favorito);
                if (resultado > 0) {
                    Toast.makeText(this, "Contato atualizado!", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Erro ao atualizar contato!", Toast.LENGTH_SHORT).show();
                }
            }

            limparCampos();
            carregarContatos();
        });

        spFiltroCategoria.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view, int position, long id) {
                carregarContatos();
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
            }
        });

        chkSomenteFavoritos.setOnCheckedChangeListener((buttonView, isChecked) -> carregarContatos());

        listViewContatos.setOnItemClickListener((parent, view, position, id) -> {
            Cursor cursor = bancoHelper.listarContatosFiltrados(
                    spFiltroCategoria.getSelectedItem().toString(),
                    chkSomenteFavoritos.isChecked()
            );

            if (cursor.moveToPosition(position)) {
                int idxId = cursor.getColumnIndexOrThrow("id");
                int idxNome = cursor.getColumnIndexOrThrow("nome");
                int idxTelefone = cursor.getColumnIndexOrThrow("telefone");
                int idxEmail = cursor.getColumnIndexOrThrow("email");
                int idxCategoria = cursor.getColumnIndexOrThrow("categoria");
                int idxCidade = cursor.getColumnIndexOrThrow("cidade");
                int idxFavorito = cursor.getColumnIndexOrThrow("favorito");

                contatoIdAtual = cursor.getInt(idxId);
                edtNome.setText(cursor.getString(idxNome));
                edtTelefone.setText(cursor.getString(idxTelefone));
                edtEmail.setText(cursor.getString(idxEmail));
                edtCidade.setText(cursor.getString(idxCidade));

                String categoria = cursor.getString(idxCategoria);
                ArrayAdapter<String> adapterCat = (ArrayAdapter<String>) spCategoria.getAdapter();
                int posCategoria = adapterCat.getPosition(categoria);
                spCategoria.setSelection(posCategoria);

                chkFavorito.setChecked(cursor.getInt(idxFavorito) == 1);
            }

            cursor.close();
        });

        listViewContatos.setOnItemLongClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < listaIds.size()) {
                int idContato = listaIds.get(position);

                new AlertDialog.Builder(this)
                        .setTitle("Excluir contato")
                        .setMessage("Deseja realmente excluir este contato?")
                        .setPositiveButton("Sim", (dialog, which) -> {
                            int resultado = bancoHelper.excluirContato(idContato);
                            if (resultado > 0) {
                                Toast.makeText(this, "Contato excluído!", Toast.LENGTH_SHORT).show();
                                carregarContatos();
                                limparCampos();
                            }
                        })
                        .setNegativeButton("Não", null)
                        .show();
            }
            return true;
        });

        carregarContatos();
    }

    private void carregarContatos() {
        Cursor cursor = bancoHelper.listarContatosFiltrados(
                spFiltroCategoria.getSelectedItem().toString(),
                chkSomenteFavoritos.isChecked()
        );

        listaContatos = new ArrayList<>();
        listaIds = new ArrayList<>();

        if (cursor.moveToFirst()) {
            int idxId = cursor.getColumnIndexOrThrow("id");
            int idxNome = cursor.getColumnIndexOrThrow("nome");
            int idxTelefone = cursor.getColumnIndexOrThrow("telefone");
            int idxEmail = cursor.getColumnIndexOrThrow("email");
            int idxCategoria = cursor.getColumnIndexOrThrow("categoria");
            int idxCidade = cursor.getColumnIndexOrThrow("cidade");

            do {
                int id = cursor.getInt(idxId);
                String nome = cursor.getString(idxNome);
                String telefone = cursor.getString(idxTelefone);
                String email = cursor.getString(idxEmail);
                String categoria = cursor.getString(idxCategoria);
                String cidade = cursor.getString(idxCidade);

                listaContatos.add(nome + " | " + telefone + " | " + email + " | " + categoria + " | " + cidade);
                listaIds.add(id);
            } while (cursor.moveToNext());
        }

        cursor.close();

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, listaContatos);
        listViewContatos.setAdapter(adapter);
    }

    private void limparCampos() {
        edtNome.setText("");
        edtTelefone.setText("");
        edtEmail.setText("");
        edtCidade.setText("");
        chkFavorito.setChecked(false);
        spCategoria.setSelection(0);
        contatoIdAtual = -1;
        btnSalvar.setText("Salvar");
    }
}