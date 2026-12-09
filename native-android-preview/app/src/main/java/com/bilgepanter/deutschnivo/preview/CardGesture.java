package com.bilgepanter.deutschnivo.preview;

/** Direction classifier in physical screen coordinates, independent of UI locale. */
final class CardGesture {
    enum Direction { NONE, LEFT, RIGHT, UP, DOWN }
    static Direction direction(float dx,float dy,float threshold){
        float x=Math.abs(dx),y=Math.abs(dy);
        if(Math.max(x,y)<threshold)return Direction.NONE;
        if(x>y*1.15f)return dx<0?Direction.LEFT:Direction.RIGHT;
        if(y>x*1.15f)return dy<0?Direction.UP:Direction.DOWN;
        return Direction.NONE; // ambiguous diagonal: do not accidentally change cards
    }
    private CardGesture(){}
}
