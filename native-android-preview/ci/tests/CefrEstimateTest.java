package com.bilgepanter.deutschnivo.preview;
public final class CefrEstimateTest {
    public static void main(String[] args){
        assert CefrEstimate.level("das Haus","Alltag").equals("A1");
        assert CefrEstimate.level("der Bahnhof","Alltag").equals("A2");
        assert CefrEstimate.level("verstehen","Alltag").equals("B1");
        assert CefrEstimate.level("die Einschränkung","Alltag").equals("B2");
        assert CefrEstimate.level("die Diskrepanz","Studium").equals("C1");
        assert CefrEstimate.level("neues Wort","Grafik & Statistik").equals("B2");
        System.out.println("CEFR_ESTIMATE_PASS");
    }
}
