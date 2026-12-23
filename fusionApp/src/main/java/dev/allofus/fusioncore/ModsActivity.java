package dev.allofus.fusioncore;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.provider.*;
import android.text.InputType;
import android.widget.*;
import dev.allofus.fusioncore.tools.Utilities;
import java.io.*;
import java.net.*;
import org.json.JSONObject;

public class ModsActivity extends Activity {
    // Troque pelo endereco do seu Worker
    static final String API = "https://SEU-WORKER.workers.dev";
    static final String JOGO = "com.innersloth.spacemafia";
    LinearLayout tela;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        tela = new LinearLayout(this);
        tela.setOrientation(LinearLayout.VERTICAL);
        tela.setPadding(48, 96, 48, 48);
        tela.setBackgroundColor(0xFFFFD400);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.chavinho);
        tela.addView(logo, -1, 500);
        botao("JOGAR", () -> startActivity(new Intent(this, SelectorActivity.class)));
        botao("ADICIONAR MOD", () -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            startActivityForResult(i, 1);
        });
        botao("CLOUD MODS", this::cloud);
        botao("PAINEL ADMINISTRATIVO", this::admin);

        // Creditos exibidos diretamente na tela inicial do aplicativo.
        TextView creditos = new TextView(this);
        creditos.setText("phenomenal o chavin e beta\\nTodos os direitos reservados ao Betinha.");
        creditos.setTextColor(0xFF1B1B00);
        creditos.setTextSize(12);
        creditos.setGravity(android.view.Gravity.CENTER);
        creditos.setPadding(12, 36, 12, 24);
        tela.addView(creditos, new LinearLayout.LayoutParams(-1, -2));

        ScrollView s = new ScrollView(this);
        s.setBackgroundColor(0xFFFFD400);
        s.addView(tela);
        setContentView(s);
        permissao();
    }

    void permissao() {
        if (Build.VERSION.SDK_INT >= 30) {
            if (!Environment.isExternalStorageManager())
                startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:" + getPackageName())));
        } else requestPermissions(new String[]{"android.permission.WRITE_EXTERNAL_STORAGE"}, 2);
    }

    void botao(String t, Runnable r) {
        Button x = new Button(this);
        x.setText(t);
        x.setTextColor(0xFFFFD400);
        x.setBackgroundColor(0xFF1B1B00);
        x.setOnClickListener(v -> r.run());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = 32;
        tela.addView(x, p);
    }

    EditText campo(LinearLayout l, String dica) {
        EditText e = new EditText(this);
        e.setHint(dica);
        l.addView(e);
        return e;
    }

    void dialogo(String titulo, LinearLayout l, Runnable ok) {
        new AlertDialog.Builder(this).setTitle(titulo).setView(l)
                .setPositiveButton("OK", (d, w) -> ok.run())
                .setNegativeButton("Cancelar", null).show();
    }

    void aviso(String m) { runOnUiThread(() -> Toast.makeText(this, m, Toast.LENGTH_LONG).show()); }

    interface Tarefa { void run() throws Exception; }
    void fundo(Tarefa t) {
        new Thread(() -> {
            try { t.run(); } catch (Exception e) { aviso("Erro: " + e.getMessage()); }
        }).start();
    }

    void salvar(InputStream in, String nome) throws IOException {
        nome = new File(nome).getName();
        if (!nome.toLowerCase().endsWith(".dll")) throw new IOException("so aceito .dll");
        File dir = new File(Utilities.getExternalFusionCoreDirectory(JOGO, null), "BepInEx/plugins");
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("sem permissao de arquivos");
        try (InputStream i = in; OutputStream o = new FileOutputStream(new File(dir, nome))) {
            byte[] buf = new byte[8192];
            for (int n; (n = i.read(buf)) > 0; ) o.write(buf, 0, n);
        }
        aviso("Mod instalado: " + nome);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != 1 || res != RESULT_OK || data == null) return;
        Uri u = data.getData();
        fundo(() -> {
            String nome;
            try (android.database.Cursor c = getContentResolver().query(u,
                    new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
                c.moveToFirst();
                nome = c.getString(0);
            }
            salvar(getContentResolver().openInputStream(u), nome);
        });
    }

    void cloud() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        EditText cod = campo(l, "Codigo do mod");
        dialogo("Cloud Mods", l, () -> {
            String c = cod.getText().toString().trim();
            fundo(() -> {
                HttpURLConnection h = (HttpURLConnection) new URL(API + "/mod?codigo=" + URLEncoder.encode(c, "UTF-8")).openConnection();
                if (h.getResponseCode() != 200) throw new IOException("codigo invalido");
                JSONObject m;
                try (BufferedReader r = new BufferedReader(new InputStreamReader(h.getInputStream()))) {
                    m = new JSONObject(r.readLine());
                }
                String url = m.getString("url");
                if (!url.startsWith("https://")) throw new IOException("link inseguro");
                salvar(new URL(url).openStream(), m.getString("nome"));
            });
        });
    }

    void admin() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        EditText senha = campo(l, "Senha");
        senha.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        EditText cod = campo(l, "Codigo novo");
        EditText nome = campo(l, "Nome do arquivo (.dll)");
        EditText url = campo(l, "Link https do mod");
        dialogo("Painel administrativo", l, () -> {
            String s = senha.getText().toString(), c = cod.getText().toString().trim(),
                    n = nome.getText().toString().trim(), u = url.getText().toString().trim();
            fundo(() -> {
                HttpURLConnection h = (HttpURLConnection) new URL(API + "/admin").openConnection();
                h.setRequestMethod("POST");
                h.setDoOutput(true);
                h.setRequestProperty("Authorization", s);
                String corpo = new JSONObject().put("codigo", c).put("nome", n).put("url", u).toString();
                try (OutputStream o = h.getOutputStream()) { o.write(corpo.getBytes("UTF-8")); }
                int status = h.getResponseCode();
                aviso(status == 200 ? "Codigo criado!" : status == 401 ? "Senha errada" : "Falhou: " + status);
            });
        });
    }
}
