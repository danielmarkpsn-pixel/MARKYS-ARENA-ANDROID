package com.markys.arena;

abstract class Classic {
    static final int white=0xfff6fcff, ink=0xff07101c, sky=0xff26c8ff, navy=0xff142a44,
        gold=0xffffc64d, red=0xffff5068, green=0xff2ace92;
    static final int[] colors={sky,red,gold,green,0xffb371ff,0xffff8334};
    interface Surface {
        void box(float x,float y,float w,float h,float radius,int color);
        void dot(float x,float y,float r,int color);
        void text(String s,float x,float y,float size,int color);
        void line(float x,float y,float endX,float endY,float width,int color);
        void sprite(int index,float x,float y,float size,float turn);
        void ball(float x,float y,float r,int color);
    }
    String end="",help="";
    // Efeito pendente pro Arcade tocar/mostrar: 1 mover, 2 captura/acerto,
    // 3 erro, 4 conquista. fxX/fxY = ponto das partículas (grade 800x1000).
    int fx,fxX=400,fxY=500;
    void event(int kind,int x,int y){fx=kind;fxX=x;fxY=y;}
    abstract void draw(Surface s);
    abstract void tap(int x,int y);
    void drag(int x,int y){}
    void release(){}
    void tick(){}
    boolean active(){return false;}
    void button(Surface s,String label,int y){
        s.box(125,y,550,92,28,0xff0067cc);
        s.text(label,400,y+46,38,white);
    }
    static Classic create(int id){
        switch(id){
            case 1:return new Chess();
            case 3:return new Domino();
            case 4:return new Pool();
            case 6:return new Sweets();
            case 7:return new SpaceAttack();
            default:throw new IllegalArgumentException();
        }
    }
}
