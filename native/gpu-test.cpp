#include <libretro.h>
#include <dlfcn.h>
#include <cassert>
#include <cstdio>
#include "gpu.h"
int main(){
 for(int cycle=0;cycle<2;cycle++){
  retro_hw_render_callback cb{};
  cb.context_type=RETRO_HW_CONTEXT_OPENGLES_VERSION;
  cb.version_major=3;cb.version_minor=cycle*2;
  cb.context_reset=[](){glClearColor(1,0,0,1);glClear(GL_COLOR_BUFFER_BIT);
    glEnable(GL_SCISSOR_TEST);glScissor(0,0,2,1);glClearColor(0,0,1,1);glClear(GL_COLOR_BUFFER_BIT);};
  cb.bottom_left_origin=true;
  assert(gpu::request(&cb)&&gpu::start(cycle));
  assert(cb.get_current_framebuffer()&&cb.get_proc_address("glClear"));
  int32_t pixels[4];gpu::read(pixels,2,2);
  assert((uint32_t)pixels[0]==0xffff0000&&(uint32_t)pixels[3]==0xff0000ff);
  EGLint dims[]={EGL_WIDTH,96,EGL_HEIGHT,48,EGL_NONE};
  gpu::output=eglCreatePbufferSurface(gpu::display,gpu::chosen,dims);
  assert(eglMakeCurrent(gpu::display,gpu::output,gpu::output,gpu::context));
  gpu::smooth=false;
  for(bool flip:{false,true}){
   gpu::api.bottom_left_origin=flip;
   assert(gpu::present(2,2));assert(glIsEnabled(GL_SCISSOR_TEST));
   glBindFramebuffer(GL_READ_FRAMEBUFFER,0);
   unsigned char pixel[4]={};
   glReadPixels(45,10,1,1,GL_RGBA,GL_UNSIGNED_BYTE,pixel);
   assert(pixel[flip?2:0]==255);
   glReadPixels(5,10,1,1,GL_RGBA,GL_UNSIGNED_BYTE,pixel);
   assert(!pixel[0]&&!pixel[1]&&!pixel[2]);
   glBindFramebuffer(GL_READ_FRAMEBUFFER,gpu::fbo);
  }
  assert(glGetError()==GL_NO_ERROR);gpu::stop();assert(!gpu::active);
 }
 puts("EGL ES3 + ES3.2, framebuffer, direct blit, letterbox, RGBA, flip, restart OK");
}
