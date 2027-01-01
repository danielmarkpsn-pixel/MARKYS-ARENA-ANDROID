#pragma once
#include <algorithm>
#include <EGL/egl.h>
#include <GLES3/gl3.h>
#ifdef __ANDROID__
#include <android/native_window_jni.h>
#endif
namespace gpu {
static EGLConfig chosen;
static EGLDisplay display=EGL_NO_DISPLAY;
static EGLContext context=EGL_NO_CONTEXT;
static EGLSurface surface=EGL_NO_SURFACE;
static retro_hw_render_callback api{};
static GLuint fbo,color,depth;
static bool active=false;
static bool request(retro_hw_render_callback* cb){
 auto type=cb->context_type;
 if(type!=RETRO_HW_CONTEXT_OPENGLES_VERSION&&type!=RETRO_HW_CONTEXT_OPENGLES3&&type!=RETRO_HW_CONTEXT_OPENGLES2)return false;
 cb->get_current_framebuffer=[]()->uintptr_t{return fbo;};
 cb->get_proc_address=[](const char* name)->retro_proc_address_t{
  auto ptr=eglGetProcAddress(name);
  return ptr?reinterpret_cast<retro_proc_address_t>(ptr):reinterpret_cast<retro_proc_address_t>(dlsym(RTLD_DEFAULT,name));
 };
 api=*cb;return true;
}
static bool start(bool ps2){
 if(!api.context_reset)return false;
 display=eglGetDisplay(EGL_DEFAULT_DISPLAY);
 if(!eglInitialize(display,nullptr,nullptr))return false;
 EGLint surfaces=EGL_PBUFFER_BIT;
#ifdef __ANDROID__
 surfaces|=EGL_WINDOW_BIT;
#endif
 EGLint cfg[]={EGL_SURFACE_TYPE,surfaces,EGL_SAMPLE_BUFFERS,0,EGL_RENDERABLE_TYPE,EGL_OPENGL_ES3_BIT,EGL_RED_SIZE,8,EGL_GREEN_SIZE,8,EGL_BLUE_SIZE,8,EGL_NONE};
 EGLConfig config;EGLint count=0;
 if(!eglChooseConfig(display,cfg,&config,1,&count)||!count){
  cfg[1]=EGL_PBUFFER_BIT;
  if(!eglChooseConfig(display,cfg,&config,1,&count)||!count)return false;
 }
 chosen=config;
 EGLint attrs[]={EGL_CONTEXT_CLIENT_VERSION,3,EGL_NONE},size[]={EGL_WIDTH,1,EGL_HEIGHT,1,EGL_NONE};
 context=eglCreateContext(display,config,EGL_NO_CONTEXT,attrs);
 surface=eglCreatePbufferSurface(display,config,size);
 if(!context||!surface||!eglMakeCurrent(display,surface,surface,context))return false;
 GLint minor=0;glGetIntegerv(GL_MINOR_VERSION,&minor);
 if((ps2&&minor<2)||api.version_major>3||(api.version_major==3&&api.version_minor>unsigned(minor)))return false;
 glGenFramebuffers(1,&fbo);glBindFramebuffer(GL_FRAMEBUFFER,fbo);
 glGenRenderbuffers(1,&color);glBindRenderbuffer(GL_RENDERBUFFER,color);
 glRenderbufferStorage(GL_RENDERBUFFER,GL_RGBA8,1024,768);
 glFramebufferRenderbuffer(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_RENDERBUFFER,color);
 glGenRenderbuffers(1,&depth);glBindRenderbuffer(GL_RENDERBUFFER,depth);
 glRenderbufferStorage(GL_RENDERBUFFER,GL_DEPTH24_STENCIL8,1024,768);
 glFramebufferRenderbuffer(GL_FRAMEBUFFER,GL_DEPTH_STENCIL_ATTACHMENT,GL_RENDERBUFFER,depth);
 if(glCheckFramebufferStatus(GL_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE)return false;
 glViewport(0,0,640,480);active=true;api.context_reset();return true;
}
static void read(int32_t* output,unsigned w,unsigned h){
 static uint32_t rgba[1024*768];
 GLint old,pack,row,rows,cols,align;
 glGetIntegerv(GL_READ_FRAMEBUFFER_BINDING,&old);glGetIntegerv(GL_PIXEL_PACK_BUFFER_BINDING,&pack);
 glGetIntegerv(GL_PACK_ROW_LENGTH,&row);glGetIntegerv(GL_PACK_SKIP_ROWS,&rows);glGetIntegerv(GL_PACK_SKIP_PIXELS,&cols);
 glGetIntegerv(GL_PACK_ALIGNMENT,&align);
 glBindFramebuffer(GL_READ_FRAMEBUFFER,fbo);glBindBuffer(GL_PIXEL_PACK_BUFFER,0);
 glPixelStorei(GL_PACK_ROW_LENGTH,0);glPixelStorei(GL_PACK_SKIP_ROWS,0);glPixelStorei(GL_PACK_SKIP_PIXELS,0);glPixelStorei(GL_PACK_ALIGNMENT,4);
 glReadPixels(0,0,w,h,GL_RGBA,GL_UNSIGNED_BYTE,rgba);
 glPixelStorei(GL_PACK_ROW_LENGTH,row);glPixelStorei(GL_PACK_SKIP_ROWS,rows);glPixelStorei(GL_PACK_SKIP_PIXELS,cols);glPixelStorei(GL_PACK_ALIGNMENT,align);
 glBindBuffer(GL_PIXEL_PACK_BUFFER,pack);glBindFramebuffer(GL_READ_FRAMEBUFFER,old);
 for(unsigned y=0;y<h;y++)for(unsigned x=0;x<w;x++){
  unsigned v=rgba[(api.bottom_left_origin?h-1-y:y)*w+x];
  output[y*w+x]=0xff000000u|((v&255)<<16)|(v&65280)|((v>>16)&255);
 }
}
static EGLSurface output=EGL_NO_SURFACE;
static bool smooth=true;
static void detach(){
 if(output){
  eglMakeCurrent(display,surface,surface,context);
  eglDestroySurface(display,output);
  output=EGL_NO_SURFACE;
 }
}
#ifdef __ANDROID__
static bool attach(JNIEnv* env,jobject view){
 detach();
 if(!active||!view)return false;
 ANativeWindow* window=ANativeWindow_fromSurface(env,view);
 if(!window)return false;
 output=eglCreateWindowSurface(display,chosen,window,nullptr);
 ANativeWindow_release(window);
 if(!output)return false;
 if(!eglMakeCurrent(display,output,output,context)){detach();return false;}
 eglSwapInterval(display,0);
 return true;
}
#endif
static bool present(unsigned w,unsigned h){
 if(!output||!w||!h)return false;
 EGLint sw=0,sh=0;
 if(!eglQuerySurface(display,output,EGL_WIDTH,&sw)||!eglQuerySurface(display,output,EGL_HEIGHT,&sh))return false;
 GLint r,d;GLboolean mask[4];GLboolean clipped=glIsEnabled(GL_SCISSOR_TEST);
 glGetIntegerv(GL_READ_FRAMEBUFFER_BINDING,&r);glGetIntegerv(GL_DRAW_FRAMEBUFFER_BINDING,&d);
 glGetBooleanv(GL_COLOR_WRITEMASK,mask);glColorMask(GL_TRUE,GL_TRUE,GL_TRUE,GL_TRUE);
 if(clipped)glDisable(GL_SCISSOR_TEST);
 glBindFramebuffer(GL_READ_FRAMEBUFFER,fbo);glBindFramebuffer(GL_DRAW_FRAMEBUFFER,0);
 const GLfloat bg[]={0,0,0,1};glClearBufferfv(GL_COLOR,0,bg);
 int u=std::min(sw/8,sh/6),cx=sw/2,cy=sh/2;
 glBlitFramebuffer(0,api.bottom_left_origin?0:h,w,api.bottom_left_origin?h:0,
  cx-4*u,cy-3*u,cx+4*u,cy+3*u,GL_COLOR_BUFFER_BIT,smooth?GL_LINEAR:GL_NEAREST);
 glBindFramebuffer(GL_DRAW_FRAMEBUFFER,d);glBindFramebuffer(GL_READ_FRAMEBUFFER,r);
 if(clipped)glEnable(GL_SCISSOR_TEST);
 glColorMask(mask[0],mask[1],mask[2],mask[3]);
 return eglSwapBuffers(display,output)==EGL_TRUE;
}
static void stop(){
 detach();
 if(active&&api.context_destroy)api.context_destroy();
 if(display){
  eglMakeCurrent(display,EGL_NO_SURFACE,EGL_NO_SURFACE,EGL_NO_CONTEXT);
  if(surface)eglDestroySurface(display,surface);
  if(context)eglDestroyContext(display,context);
  eglTerminate(display);
 }
 active=false;display=EGL_NO_DISPLAY;surface=EGL_NO_SURFACE;context=EGL_NO_CONTEXT;api={};fbo=color=depth=0;
}
}
