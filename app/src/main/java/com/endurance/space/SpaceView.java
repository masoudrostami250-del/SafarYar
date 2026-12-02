package com.endurance.space;
import android.content.Context;
import android.opengl.GLSurfaceView;
import android.view.MotionEvent;
public class SpaceView extends GLSurfaceView {
    private final SpaceRenderer renderer; private float oldX,oldY,oldDistance;
    public SpaceView(Context c){super(c);setEGLContextClientVersion(2);renderer=new SpaceRenderer();setRenderer(renderer);setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);}
    public void setDestination(int d){renderer.setDestination(d);}
    public void setEarthBitmap(android.graphics.Bitmap bitmap){queueEvent(()->renderer.setEarthBitmap(bitmap));}
    public void startLaunch(){renderer.startLaunch();}
    public boolean toggleScouts(){return renderer.toggleScouts();}
    public void move(float x,float y,float z){renderer.move(x,y,z);}
    @Override public boolean onTouchEvent(MotionEvent e){
        if(e.getPointerCount()==1){if(e.getAction()==MotionEvent.ACTION_DOWN){oldX=e.getX();oldY=e.getY();return true;}if(e.getAction()==MotionEvent.ACTION_MOVE){renderer.rotate(e.getX()-oldX,e.getY()-oldY);oldX=e.getX();oldY=e.getY();return true;}}
        if(e.getPointerCount()>=2){float dx=e.getX(0)-e.getX(1),dy=e.getY(0)-e.getY(1),d=(float)Math.sqrt(dx*dx+dy*dy);if(e.getAction()==MotionEvent.ACTION_POINTER_DOWN)oldDistance=d;else if(e.getAction()==MotionEvent.ACTION_MOVE&&oldDistance>0){renderer.zoom((oldDistance-d)*.015f);oldDistance=d;return true;}}
        return true;
    }
}