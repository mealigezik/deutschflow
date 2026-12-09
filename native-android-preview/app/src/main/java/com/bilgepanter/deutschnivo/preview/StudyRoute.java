package com.bilgepanter.deutschnivo.preview;

/** TestDaF-oriented ordering, not a certified CEFR classification of individual words. */
final class StudyRoute {
    static int priority(String category){
        switch(category){
            case "TestDaF & bağlaçlar": return 0;
            case "Grafik & istatistik": return 1;
            case "Öğrenme & iletişim": return 2;
            case "Çevre & edilgen yapı": return 3;
            case "Şehir & tarım": return 4;
            case "HAWK kelime defteri": return 5;
            default: return 6;
        }
    }
    private StudyRoute(){}
}
