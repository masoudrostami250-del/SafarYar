package com.endurance.space;

import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import java.nio.*;
import java.util.Random;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

public class SpaceRenderer implements GLSurfaceView.Renderer {
    private final float[] projection=new float[16], view=new float[16], vp=new float[16], model=new float[16], mvp=new float[16];
    private int program, position, colorHandle, matrixHandle;
    private int texProgram, texPosition, texCoord, texSampler, earthTexture;
    private FloatBuffer uvBuffer;
    private android.graphics.Bitmap earthBitmap;
    private FloatBuffer starBuffer;
    private int destination=0; private boolean scoutsDetached=false;
    private float yaw=22, pitch=12, distance=13, moveX=0, moveY=0, moveZ=0;
    private long start;
    private long launchStart;
    private Mesh sphere, ring, ship;
    private static class Mesh { FloatBuffer data; int count; Mesh(float[] a){count=a.length/3;data=ByteBuffer.allocateDirect(a.length*4).order(ByteOrder.nativeOrder()).asFloatBuffer();data.put(a).position(0);} }

    public synchronized void setEarthBitmap(android.graphics.Bitmap bitmap){earthBitmap=bitmap;if(bitmap!=null&&texProgram!=0)uploadEarthTexture();}
    public synchronized void rotate(float x,float y){yaw+=x*.35f;pitch=Math.max(-75,Math.min(75,pitch+y*.35f));}
    public synchronized void zoom(float z){distance=Math.max(2.2f,Math.min(65f,distance+z));}
    public synchronized void move(float x,float y,float z){moveX=Math.max(-25,Math.min(25,moveX+x));moveY=Math.max(-25,Math.min(25,moveY+y));moveZ=Math.max(-25,Math.min(25,moveZ+z));}
    public synchronized void setDestination(int d){destination=d;moveX=moveY=moveZ=0;distance=(d==0?18:d==1?12:d==2?30:10);}
    public synchronized void startLaunch(){destination=4;launchStart=System.currentTimeMillis();moveX=moveY=moveZ=0;distance=19;scoutsDetached=false;}
    public synchronized boolean toggleScouts(){scoutsDetached=!scoutsDetached;return scoutsDetached;}

    @Override public void onSurfaceCreated(GL10 gl,EGLConfig config){
        GLES20.glClearColor(.002f,.004f,.018f,1); GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        String vs="attribute vec4 aPosition; uniform mat4 uMVP; void main(){gl_Position=uMVP*aPosition;}";
        String fs="precision mediump float; uniform vec4 uColor; void main(){gl_FragColor=uColor;}";
        program=GLES20.glCreateProgram();int v=shader(GLES20.GL_VERTEX_SHADER,vs),f=shader(GLES20.GL_FRAGMENT_SHADER,fs);
        GLES20.glAttachShader(program,v);GLES20.glAttachShader(program,f);GLES20.glLinkProgram(program);
        position=GLES20.glGetAttribLocation(program,"aPosition");matrixHandle=GLES20.glGetUniformLocation(program,"uMVP");colorHandle=GLES20.glGetUniformLocation(program,"uColor");
        String tvs="attribute vec4 aPosition;attribute vec2 aUV;uniform mat4 uMVP;varying vec2 vUV;void main(){gl_Position=uMVP*aPosition;vUV=aUV;}";
        String tfs="precision mediump float;uniform sampler2D uTex;varying vec2 vUV;void main(){gl_FragColor=texture2D(uTex,vUV);}";
        texProgram=GLES20.glCreateProgram();int tv=shader(GLES20.GL_VERTEX_SHADER,tvs),tf=shader(GLES20.GL_FRAGMENT_SHADER,tfs);
        GLES20.glAttachShader(texProgram,tv);GLES20.glAttachShader(texProgram,tf);GLES20.glLinkProgram(texProgram);
        texPosition=GLES20.glGetAttribLocation(texProgram,"aPosition");texCoord=GLES20.glGetAttribLocation(texProgram,"aUV");texSampler=GLES20.glGetUniformLocation(texProgram,"uTex");
        buildUv();if(earthBitmap!=null)uploadEarthTexture();
        Random r=new Random(31);float[] stars=new float[2400];
        for(int i=0;i<800;i++){stars[i*3]=(r.nextFloat()-.5f)*110;stars[i*3+1]=(r.nextFloat()-.5f)*75;stars[i*3+2]=(r.nextFloat()-.5f)*110;}
        starBuffer=ByteBuffer.allocateDirect(stars.length*4).order(ByteOrder.nativeOrder()).asFloatBuffer();starBuffer.put(stars).position(0);
        sphere=makeSphere(22,28);ring=makeRing(1.7f,3.2f,100);ship=makeShip();start=System.currentTimeMillis();
    }
    private int shader(int type,String src){int s=GLES20.glCreateShader(type);GLES20.glShaderSource(s,src);GLES20.glCompileShader(s);return s;}
    @Override public void onSurfaceChanged(GL10 gl,int w,int h){GLES20.glViewport(0,0,w,h);Matrix.perspectiveM(projection,0,55,(float)w/Math.max(1,h),.1f,180);}
    private Mesh makeSphere(int stacks,int slices){
        float[] a=new float[stacks*slices*6*3];int k=0;
        for(int i=0;i<stacks;i++){float p0=(float)Math.PI*i/stacks,p1=(float)Math.PI*(i+1)/stacks;
            for(int j=0;j<slices;j++){float t0=(float)(2*Math.PI*j/slices),t1=(float)(2*Math.PI*(j+1)/slices);
                float[] q0=point(p0,t0),q1=point(p1,t0),q2=point(p1,t1),q3=point(p0,t1);
                for(float x:new float[]{q0[0],q0[1],q0[2],q1[0],q1[1],q1[2],q2[0],q2[1],q2[2],q0[0],q0[1],q0[2],q2[0],q2[1],q2[2],q3[0],q3[1],q3[2]})a[k++]=x;
            }}
        return new Mesh(a);
    }
    private void buildUv(){
        int stacks=22,slices=28;float[] uv=new float[stacks*slices*12];
        int k=0;
        for(int i=0;i<stacks;i++)for(int j=0;j<slices;j++){
            float u0=(float)j/slices,u1=(float)(j+1)/slices,v0=(float)i/stacks,v1=(float)(i+1)/stacks;
            float[][] q={{u0,1-v0},{u0,1-v1},{u1,1-v1},{u0,1-v0},{u1,1-v1},{u1,1-v0}};
            for(float[] a:q){uv[k++]=a[0];uv[k++]=a[1];}
        }
        uvBuffer=ByteBuffer.allocateDirect(uv.length*4).order(ByteOrder.nativeOrder()).asFloatBuffer();uvBuffer.put(uv).position(0);
    }
    private void uploadEarthTexture(){
        if(earthTexture!=0){int[] old={earthTexture};GLES20.glDeleteTextures(1,old,0);}
        int[] id=new int[1];GLES20.glGenTextures(1,id,0);earthTexture=id[0];GLES20.glBindTexture(GLES20.GL_TEXTURE_2D,earthTexture);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,GLES20.GL_TEXTURE_MIN_FILTER,GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,GLES20.GL_TEXTURE_MAG_FILTER,GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,GLES20.GL_TEXTURE_WRAP_S,GLES20.GL_REPEAT);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,GLES20.GL_TEXTURE_WRAP_T,GLES20.GL_CLAMP_TO_EDGE);
        android.opengl.GLUtils.texImage2D(GLES20.GL_TEXTURE_2D,0,earthBitmap,0);
    }
    private void drawEarth(float rotation){
        if(earthTexture==0){draw(sphere,0,-8.5f,0,8,8,8,.035f,.19f,.48f,rotation);return;}
        Matrix.setIdentityM(model,0);Matrix.translateM(model,0,0,-8.5f,0);Matrix.rotateM(model,0,rotation,0,1,0);Matrix.scaleM(model,0,8,8,8);Matrix.multiplyMM(mvp,0,vp,0,model,0);
        GLES20.glUseProgram(texProgram);GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(texProgram,"uMVP"),1,false,mvp,0);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);GLES20.glBindTexture(GLES20.GL_TEXTURE_2D,earthTexture);GLES20.glUniform1i(texSampler,0);
        GLES20.glEnableVertexAttribArray(texPosition);GLES20.glVertexAttribPointer(texPosition,3,GLES20.GL_FLOAT,false,0,sphere.data);
        GLES20.glEnableVertexAttribArray(texCoord);GLES20.glVertexAttribPointer(texCoord,2,GLES20.GL_FLOAT,false,0,uvBuffer);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,sphere.count);GLES20.glDisableVertexAttribArray(texPosition);GLES20.glDisableVertexAttribArray(texCoord);GLES20.glUseProgram(program);
    }
    private float[] point(float p,float t){return new float[]{(float)(Math.sin(p)*Math.cos(t)),(float)Math.cos(p),(float)(Math.sin(p)*Math.sin(t))};}
    private Mesh makeRing(float inner,float outer,int n){float[] a=new float[n*6*3];int k=0;for(int i=0;i<n;i++){double t=2*Math.PI*i/n,u=2*Math.PI*(i+1)/n;float x=(float)Math.cos(t),z=(float)Math.sin(t),x2=(float)Math.cos(u),z2=(float)Math.sin(u);float[][] q={{inner*x,0,inner*z},{outer*x,0,outer*z},{outer*x2,0,outer*z2},{inner*x,0,inner*z},{outer*x2,0,outer*z2},{inner*x2,0,inner*z2}};for(float[] v:q)for(float c:v)a[k++]=c;}return new Mesh(a);}
    private Mesh makeShip(){return new Mesh(new float[]{0,0,1, -.45f,-.2f,-.55f, .45f,-.2f,-.55f, 0,0,1, .45f,-.2f,-.55f, 0,.3f,-.35f, 0,0,1, 0,.3f,-.35f, -.45f,-.2f,-.55f});}
    private void draw(Mesh mesh,float x,float y,float z,float sx,float sy,float sz,float r,float g,float b,float rot){
        Matrix.setIdentityM(model,0);Matrix.translateM(model,0,x,y,z);Matrix.rotateM(model,0,rot,0,1,0);Matrix.scaleM(model,0,sx,sy,sz);Matrix.multiplyMM(mvp,0,vp,0,model,0);
        GLES20.glUniformMatrix4fv(matrixHandle,1,false,mvp,0);GLES20.glUniform4f(colorHandle,r,g,b,1);GLES20.glEnableVertexAttribArray(position);GLES20.glVertexAttribPointer(position,3,GLES20.GL_FLOAT,false,0,mesh.data);GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,mesh.count);GLES20.glDisableVertexAttribArray(position);
    }
    @Override public void onDrawFrame(GL10 gl){
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT|GLES20.GL_DEPTH_BUFFER_BIT);
        synchronized(this){if(destination==4){float la=Math.min(22f,Math.max(0,(System.currentTimeMillis()-launchStart)/1000f*1.25f));Matrix.setLookAtM(view,0,0,la+3.0f,19,0,la,0,0,1,0);}else{double y=Math.toRadians(yaw),p=Math.toRadians(pitch);float cx=moveX+(float)(Math.sin(y)*Math.cos(p)*distance),cy=moveY+(float)(Math.sin(p)*distance),cz=moveZ+(float)(Math.cos(y)*Math.cos(p)*distance);Matrix.setLookAtM(view,0,cx,cy,cz,moveX,moveY,moveZ,0,1,0);}}
        Matrix.multiplyMM(vp,0,projection,0,view,0);GLES20.glUseProgram(program);
        GLES20.glUniformMatrix4fv(matrixHandle,1,false,vp,0);GLES20.glUniform4f(colorHandle,.65f,.76f,1,1);GLES20.glEnableVertexAttribArray(position);GLES20.glVertexAttribPointer(position,3,GLES20.GL_FLOAT,false,0,starBuffer);GLES20.glDrawArrays(GLES20.GL_POINTS,0,800);GLES20.glDisableVertexAttribArray(position);
        float t=(System.currentTimeMillis()-start)/1000f;
        if(destination==4){float elapsed=Math.max(0,(System.currentTimeMillis()-launchStart)/1000f);float altitude=Math.min(22f,elapsed*1.25f);drawEarth(t*2.0f);draw(ship,0,.35f+altitude,0,.62f,.62f,1.35f,.78f,.82f,.9f,0);draw(ship,-.85f,-.15f+altitude,0,.18f,.18f,.42f,.78f,.82f,.88f,0);draw(ship,.85f,-.15f+altitude,0,.18f,.18f,.42f,.78f,.82f,.88f,0);}
        else if(destination==0){draw(sphere,0,0,0,2.1f,2.1f,2.1f,1,.62f,.18f,0);draw(sphere,5,0,0,.7f,.7f,.7f,.3f,.6f,1,t*12);draw(sphere,8,0,-1,1,1,1,.75f,.5f,.2f,t*7);draw(ring,8,0,-1,1,1,1,.7f,.62f,.38f,0);}
        else if(destination==1){draw(sphere,0,0,0,2,2,2,.78f,.58f,.32f,t*2);draw(ring,0,0,0,1,1,1,.8f,.72f,.5f,0);draw(sphere,3.1f,.2f,0,.13f,.13f,.13f,.7f,.8f,.9f,t*25);draw(sphere,-3.5f,-.1f,0,.1f,.1f,.1f,.65f,.7f,.85f,t*18);}
        else if(destination==2){draw(sphere,0,0,0,5,5,5,.3f,.48f,.9f,t*.2f);draw(sphere,3,1,0,1.3f,1.3f,1.3f,.55f,.65f,1,-t*3);}
        else {draw(sphere,0,0,0,2.6f,2.6f,2.6f,.015f,.01f,.025f,0);draw(ring,0,0,0,1,1,1,.95f,.48f,.18f,t*8);}
        draw(ship,(float)Math.sin(t*.55)*2,1.1f,(float)Math.cos(t*.55)*2,.35f,.35f,.7f,.65f,.85f,1,t*35);
        draw(ship,(float)Math.sin(t*.38+2)*3,-1.2f,(float)Math.cos(t*.38+2)*3,.25f,.25f,.55f,.95f,.72f,.3f,-t*27);
    }
}
