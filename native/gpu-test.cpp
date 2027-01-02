#include <libretro.h>
#include <dlfcn.h>
#include <cassert>
#include <cstdio>
#include <vector>
#include "gpu.h"
int main(){
 // minor 0 = Flycast, 1 = Citra (GLES 3.1, não 3.2), 2 = PS2 (Arena Disco 64, OpenGL ES).
 for(int cycle=0;cycle<3;cycle++){
  retro_hw_render_callback cb{};
  cb.context_type=RETRO_HW_CONTEXT_OPENGLES_VERSION;
  cb.version_major=3;cb.version_minor=cycle;
  cb.context_reset=[](){glClearColor(1,0,0,1);glClear(GL_COLOR_BUFFER_BIT);
    glEnable(GL_SCISSOR_TEST);glScissor(0,0,2,1);glClearColor(0,0,1,1);glClear(GL_COLOR_BUFFER_BIT);};
  cb.bottom_left_origin=true;
  assert(gpu::request(&cb)&&gpu::start(cycle==2));
  assert(cb.get_current_framebuffer()&&cb.get_proc_address("glClear"));
  int32_t pixels[4];gpu::read(pixels,2,2);
  assert((uint32_t)pixels[0]==0xffff0000&&(uint32_t)pixels[3]==0xff0000ff);
  // FBO cresce além de 1024x768 e lê o quadro inteiro.
  assert(gpu::resize(1600,1200)&&gpu::fbW>=1600&&gpu::fbH>=1200);
  glBindFramebuffer(GL_FRAMEBUFFER,gpu::fbo);
  glDisable(GL_SCISSOR_TEST);glViewport(0,0,1600,1200);
  glClearColor(0,1,0,1);glClear(GL_COLOR_BUFFER_BIT);
  std::vector<int32_t> big(1600*1200);
  gpu::read(big.data(),1600,1200);
  assert((uint32_t)big[0]==0xff00ff00&&(uint32_t)big[1600*1200-1]==0xff00ff00);
  assert(!gpu::resize(3000,2000));
  glBindFramebuffer(GL_FRAMEBUFFER,gpu::fbo);
  glDisable(GL_SCISSOR_TEST);glClearColor(1,0,0,1);glClear(GL_COLOR_BUFFER_BIT);
  glEnable(GL_SCISSOR_TEST);glScissor(0,0,2,1);glClearColor(0,0,1,1);glClear(GL_COLOR_BUFFER_BIT);
  glViewport(0,0,640,480);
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
 // Pedido tardio: prepare antes, request durante o "load" entrega reset já.
 static bool lateReset=false;
 assert(gpu::prepare(false));
 retro_hw_render_callback late{};
 late.context_type=RETRO_HW_CONTEXT_OPENGLES_VERSION;
 late.version_major=3;late.version_minor=1;
 late.context_reset=[](){lateReset=true;};
 assert(gpu::request(&late)&&lateReset);
 gpu::stop();
 puts("EGL ES3.0/3.1/3.2, FBO dinâmico 1600x1200, direct blit, letterbox, RGBA, flip, reset tardio, restart OK");
}
