package com.anthonyfu;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    /** 每筆依序為:朝代、畫名、作者、簡介 */
    private static final String[][] ARTWORKS = {
            {"宋", "谿山行旅圖", "范寬", "巨大的主山迎面矗立，山腳下一隊旅人正緩緩走過。"},
            {"宋", "早春圖", "郭熙", "作於 1072 年，描繪冬去春來、雲霧浮動的山林。"},
            {"宋", "清明上河圖", "張擇端", "以長卷描繪北宋汴京的街市、橋梁、舟船與人群。"},
            {"元", "鵲華秋色圖", "趙孟頫", "描繪濟南鵲山與華不注山一帶的秋日景色。"},
            {"元", "富春山居圖", "黃公望", "描繪富春江兩岸的山水，後因火燒而分為兩段。"},
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        LinearLayout list = findViewById(R.id.artwork_list);
        LayoutInflater inflater = getLayoutInflater();
        for (String[] artwork : ARTWORKS) {
            View item = inflater.inflate(R.layout.item_artwork, list, false);
            ((TextView) item.findViewById(R.id.dynasty)).setText(artwork[0]);
            ((TextView) item.findViewById(R.id.title)).setText(artwork[1]);
            ((TextView) item.findViewById(R.id.artist)).setText(artwork[2]);
            ((TextView) item.findViewById(R.id.description)).setText(artwork[3]);
            list.addView(item);
        }
    }
}
