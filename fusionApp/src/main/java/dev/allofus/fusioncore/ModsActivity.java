package dev.allofus.fusioncore;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

public class ModsActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        TextView credits = new TextView(this);
        credits.setText("phenomenal o chavin e beta\nTodos os direitos reservados ao Betinha.");
        credits.setGravity(Gravity.CENTER);
        layout.addView(credits);
        setContentView(layout);
    }
}
