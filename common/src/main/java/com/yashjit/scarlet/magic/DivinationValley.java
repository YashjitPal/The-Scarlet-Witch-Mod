package com.yashjit.scarlet.magic;

/** Shared terrain profile, measured from the floor of the great hall. */
public final class DivinationValley {
    public static final int OLD_LENGTH=148, EXTRA=448, LENGTH=OLD_LENGTH+EXTRA, RISE=13, WIDTH=37, BACK=30;
    static final int JOIN=-100;
    static boolean middle(int z) { return z>=JOIN-EXTRA && z<JOIN; }
    /** Coordinates of the retained entrance and summit in the original valley. */
    public static int originalZ(int z) { return z<JOIN-EXTRA?z+EXTRA:z; }
    public static int trail(int z) {
        if(middle(z)) {
            double t=z-JOIN+EXTRA;
            double blend=Math.clamp(Math.min(t,EXTRA-t)/18,0,1);
            return (int)Math.round(originalTrail(JOIN)+blend*(10*Math.sin(t*.036)+5*Math.sin(t*.078+1.5)));
        }
        return originalTrail(originalZ(z));
    }
    static int originalTrail(int z) {
        double open=Math.clamp((z+142)/13.0,0,1)*Math.clamp((-z-18)/18.0,0,1);
        return (int)Math.round(open*(5.5*Math.sin((z+124)*.062)+2.8*Math.sin((z+102)*.118)));
    }
    public static int floor(int x,int z) {
        if(middle(z)) {
            double t=z-JOIN+EXTRA;
            double blend=Math.clamp(Math.min(t,EXTRA-t)/18,0,1);
            double bank=Math.clamp((Math.abs(x-trail(z))-4)/22.0,0,1);
            double surface=-RISE+2.4*(1-Math.cos(t*.045))+bank*(6+3*Math.sin(t*.083+x*.11));
            return (int)Math.round((1-blend)*originalFloor(x,JOIN)+blend*surface);
        }
        return originalFloor(x,originalZ(z));
    }
    static int originalFloor(int x,int z) {
        double rise=Math.clamp((z+98)/76.0,0,1);
        int road=(int)Math.round(-RISE*(1-rise*rise*(3-2*rise)));
        double edge=Math.clamp((Math.abs(x-originalTrail(z))-4)/23.0,0,1);
        double hill=4+2.9*Math.sin(z*.074+x*.088)+2.1*Math.sin(z*.143-x*.053);
        return road+(int)Math.round(edge*hill*Math.clamp((z+140)/12.0,0,1));
    }
    private DivinationValley() {}
}
