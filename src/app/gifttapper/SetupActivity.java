package app.gifttapper;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.widget.*;

public final class SetupActivity extends Activity {
    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(24 * getResources().getDisplayMetrics().density);
        page.setPadding(pad, pad, pad, pad);
        TextView instructions = new TextView(this);
        instructions.setText("선물 탭\n\n접근성에서 선물 탭을 켜고 원 메뉴를 표시하세요.\n쿠키런에서 두 위치를 하나씩 지정한 뒤, 결과 화면에서 자동 뽑기를 시작하세요.\n\n추가로 뽑을 횟수 (1~9999)");
        instructions.setTextSize(17);
        page.addView(instructions);

        EditText count = new EditText(this);
        count.setInputType(InputType.TYPE_CLASS_NUMBER);
        count.setText(Integer.toString(getSharedPreferences("config", MODE_PRIVATE).getInt("count", 3)));
        page.addView(count);
        Button show = new Button(this);
        show.setText("횟수 저장 및 원 메뉴 표시");
        show.setOnClickListener(v -> {
            int rounds;
            try { rounds = Integer.parseInt(count.getText().toString()); }
            catch (NumberFormatException e) { rounds = 0; }
            if (rounds < 1 || rounds > 9999) {
                count.setError("1~9999 사이의 숫자를 입력하세요");
                return;
            }
            getSharedPreferences("config", MODE_PRIVATE).edit().putInt("count", rounds).apply();
            if (TapService.connected == null) openAccessibility();
            else TapService.connected.showMenu(false);
        });
        page.addView(show);
        Button settings = new Button(this);
        settings.setText("접근성 설정 열기");
        settings.setOnClickListener(v -> openAccessibility());
        page.addView(settings);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(page);
        setContentView(scroll);
    }

    private void openAccessibility() {
        startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
    }
}
