package com.bilgepanter.deutschnivo.preview;
/** Stable category colors; meaning and rating are never conveyed by color alone. */
final class AuroraPalette {
    static int[] colors(String category){
        switch(category){
            case "TestDaF & bağlaçlar": case "Çevre & edilgen yapı": return new int[]{0xff3d305b,0xffe7dfff,0xffc7b5f8};
            case "Grafik & istatistik": case "Şehir & tarım": return new int[]{0xff19483f,0xffd7f5e9,0xff83d8c8};
            default: return new int[]{0xff243b59,0xffddebff,0xffa9c9ff};
        }
    }
    static double luminance(int color){double[] v={(color>>16&255)/255.,(color>>8&255)/255.,(color&255)/255.};for(int i=0;i<3;i++)v[i]=v[i]<=.04045?v[i]/12.92:Math.pow((v[i]+.055)/1.055,2.4);return .2126*v[0]+.7152*v[1]+.0722*v[2];}
    static double contrast(int a,int b){double x=luminance(a),y=luminance(b);return (Math.max(x,y)+.05)/(Math.min(x,y)+.05);}
    private AuroraPalette(){}
}
