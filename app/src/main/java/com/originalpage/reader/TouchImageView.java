package com.originalpage.reader;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.*;
import android.widget.ImageView;

final class TouchImageView extends ImageView {
    private final Matrix matrix = new Matrix(); private final float[] values = new float[9]; private float scale=1f, minScale=1f, lastX, lastY; private int mode=0; private final ScaleGestureDetector detector;
    TouchImageView(Context context) { super(context); setScaleType(ScaleType.MATRIX); detector=new ScaleGestureDetector(context,new ScaleGestureDetector.SimpleOnScaleGestureListener(){ public boolean onScale(ScaleGestureDetector d){ scale=Math.max(minScale,Math.min(8f,scale*d.getScaleFactor())); matrix.setScale(scale,scale,d.getFocusX(),d.getFocusY()); setImageMatrix(matrix); return true; }}); }
    void reset() { fit(); }
    @Override public boolean onTouchEvent(android.view.MotionEvent event) { detector.onTouchEvent(event); switch(event.getActionMasked()){ case MotionEvent.ACTION_DOWN: lastX=event.getX();lastY=event.getY();mode=1;return true; case MotionEvent.ACTION_MOVE: if(!detector.isInProgress()&&mode==1){ matrix.postTranslate(event.getX()-lastX,event.getY()-lastY);lastX=event.getX();lastY=event.getY();setImageMatrix(matrix);} return true; case MotionEvent.ACTION_UP: mode=0; return true; } return true; }
    @Override protected void onSizeChanged(int w,int h,int oldw,int oldh){ super.onSizeChanged(w,h,oldw,oldh); fit(); }
    private void fit(){ Drawable d=getDrawable(); if(d==null||getWidth()==0||getHeight()==0)return; float sx=(float)getWidth()/d.getIntrinsicWidth(), sy=(float)getHeight()/d.getIntrinsicHeight(); minScale=Math.min(sx,sy);scale=minScale;float dx=(getWidth()-d.getIntrinsicWidth()*scale)/2f,dy=(getHeight()-d.getIntrinsicHeight()*scale)/2f;matrix.setScale(scale,scale);matrix.postTranslate(dx,dy);setImageMatrix(matrix); }
}
