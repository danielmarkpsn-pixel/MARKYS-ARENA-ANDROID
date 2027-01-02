#pragma once
#ifdef __ANDROID__
#define VK_USE_PLATFORM_ANDROID_KHR
#include <android/native_window_jni.h>
#endif
#include "libretro_vulkan.h"
#include <algorithm>
#include <vector>
#include <mutex>
#include <cstring>
#include <atomic>
namespace arena_vk {
using namespace std;
static retro_hw_render_context_negotiation_interface_vulkan neg{};
static retro_hw_render_callback hw{};
static retro_hw_render_interface_vulkan api{};
static bool enabled=false,started=false,negotiated=false,wide=false;
static VkSurfaceKHR surface;
static VkSwapchainKHR chain;
static VkExtent2D extent;
static VkCommandPool pool;
struct Slot { VkCommandBuffer cmd; VkSemaphore acquired; VkFence fence; };
static Slot slots[2]{};
static unsigned indexNow=0;
static vector<VkImage> images;
static vector<VkSemaphore> finished,waits;
static vector<VkCommandBuffer> pending;
static VkSemaphore signal;
static retro_vulkan_image src{};
static recursive_mutex gate;
static atomic<bool> error{false},delivered{false};
static atomic<unsigned> count{0};
static uint64_t timeoutNs=1500000000ULL;
static bool waitSlot(){
 auto f=slots[indexNow].fence;
 return f&&vkWaitForFences(api.device,1,&f,VK_TRUE,timeoutNs)==VK_SUCCESS;
}
static void callbacks(){
 api.interface_type=RETRO_HW_RENDER_INTERFACE_VULKAN;
 api.interface_version=RETRO_HW_RENDER_INTERFACE_VULKAN_VERSION;
 api.handle=&api;
 api.get_device_proc_addr=vkGetDeviceProcAddr;
 api.get_instance_proc_addr=vkGetInstanceProcAddr;
 api.lock_queue=[](void*){gate.lock();};api.unlock_queue=[](void*){gate.unlock();};
 api.get_sync_index=[](void*){return indexNow;};
 api.get_sync_index_mask=[](void*){return 3u;};
 api.wait_sync_index=[](void*){lock_guard<recursive_mutex> g(gate);if(!waitSlot())error=true;};
 api.set_image=[](void*,const retro_vulkan_image* image,uint32_t n,const VkSemaphore* sem,uint32_t family){
  lock_guard<recursive_mutex> g(gate);
  if(!image||!image->create_info.image||(family!=api.queue_index&&family!=VK_QUEUE_FAMILY_IGNORED)){error=true;return;}
  src=*image;waits.clear();if(n)waits.assign(sem,sem+n);
 };
 api.set_command_buffers=[](void*,uint32_t n,const VkCommandBuffer* cmds){
  lock_guard<recursive_mutex> g(gate);if(n)pending.insert(pending.end(),cmds,cmds+n);
 };
 api.set_signal_semaphore=[](void*,VkSemaphore sem){lock_guard<recursive_mutex> g(gate);signal=sem;};
}
static bool env(unsigned cmd,void* v){
 if(!v)return false;
 switch(cmd){
 case RETRO_ENVIRONMENT_GET_PREFERRED_HW_RENDER:
  *(retro_hw_context_type*)v=RETRO_HW_CONTEXT_VULKAN;return true;
 case RETRO_ENVIRONMENT_SET_HW_RENDER:{
  auto p=(retro_hw_render_callback*)v;
  if(p->context_type!=RETRO_HW_CONTEXT_VULKAN||!p->context_reset)return false;
  p->get_current_framebuffer=[]()->uintptr_t{return 0;};
  p->get_proc_address=[](const char* n){return (retro_proc_address_t)vkGetInstanceProcAddr(api.instance,n);};
  hw=*p;return true;
 }
 case RETRO_ENVIRONMENT_GET_HW_RENDER_CONTEXT_NEGOTIATION_INTERFACE_SUPPORT:{
  auto p=(retro_hw_render_context_negotiation_interface*)v;
  if(p->interface_type!=RETRO_HW_RENDER_CONTEXT_NEGOTIATION_INTERFACE_VULKAN)return false;
  p->interface_version=2;return true;
 }
 case RETRO_ENVIRONMENT_SET_HW_RENDER_CONTEXT_NEGOTIATION_INTERFACE:{
  auto p=(decltype(neg)*)v;
  if(p->interface_type!=RETRO_HW_RENDER_CONTEXT_NEGOTIATION_INTERFACE_VULKAN||!p->interface_version)return false;
  neg={};memcpy(&neg,p,p->interface_version>=2?sizeof(neg):offsetof(decltype(neg),create_instance));return true;
 }
 case RETRO_ENVIRONMENT_GET_HW_RENDER_INTERFACE:
  if(!api.device)return false;
  *(retro_hw_render_interface_vulkan**)v=&api;return true;
 default:return false;
 }
}
static VkDevice wrap(VkPhysicalDevice gpu,void*,const VkDeviceCreateInfo* request){
 VkDeviceCreateInfo ci=*request;vector<const char*> ext{VK_KHR_SWAPCHAIN_EXTENSION_NAME};
 for(uint32_t i=0;i<ci.enabledExtensionCount;i++){
  const char* s=ci.ppEnabledExtensionNames[i];if(strcmp(s,ext[0]))ext.push_back(s);
 }
 ci.enabledExtensionCount=ext.size();ci.ppEnabledExtensionNames=ext.data();
 VkDevice device{};return vkCreateDevice(gpu,&ci,nullptr,&device)==VK_SUCCESS?device:VK_NULL_HANDLE;
}
static bool makeInstance(){
 VkInstanceCreateInfo ci{VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO};
 const char* extensions[]={VK_KHR_SURFACE_EXTENSION_NAME,
#ifdef __ANDROID__
 VK_KHR_ANDROID_SURFACE_EXTENSION_NAME,
#else
 VK_EXT_HEADLESS_SURFACE_EXTENSION_NAME,
#endif
 VK_KHR_GET_PHYSICAL_DEVICE_PROPERTIES_2_EXTENSION_NAME};
 ci.ppEnabledExtensionNames=extensions;ci.enabledExtensionCount=3;
 if(neg.get_application_info)ci.pApplicationInfo=neg.get_application_info();
 VkApplicationInfo app{VK_STRUCTURE_TYPE_APPLICATION_INFO};if(ci.pApplicationInfo)app=*ci.pApplicationInfo;if(app.apiVersion<VK_API_VERSION_1_1)app.apiVersion=VK_API_VERSION_1_1;ci.pApplicationInfo=&app;
 return vkCreateInstance(&ci,nullptr,&api.instance)==VK_SUCCESS;
}
static bool makeSurface(void* window){
#ifdef __ANDROID__
 VkAndroidSurfaceCreateInfoKHR ci{VK_STRUCTURE_TYPE_ANDROID_SURFACE_CREATE_INFO_KHR};
 ci.window=(ANativeWindow*)window;
 return window&&vkCreateAndroidSurfaceKHR(api.instance,&ci,nullptr,&surface)==VK_SUCCESS;
#else
 auto create=(PFN_vkCreateHeadlessSurfaceEXT)vkGetInstanceProcAddr(api.instance,"vkCreateHeadlessSurfaceEXT");
 VkHeadlessSurfaceCreateInfoEXT ci{VK_STRUCTURE_TYPE_HEADLESS_SURFACE_CREATE_INFO_EXT};
 return create&&create(api.instance,&ci,nullptr,&surface)==VK_SUCCESS;
#endif
}
static bool device(){
 uint32_t n=0;VkPhysicalDevice gpu{};
 if(vkEnumeratePhysicalDevices(api.instance,&n,nullptr)!=VK_SUCCESS||!n)return false;
 vector<VkPhysicalDevice> all(n);
 if(vkEnumeratePhysicalDevices(api.instance,&n,all.data())!=VK_SUCCESS)return false;
 gpu=all[0];retro_vulkan_context ctx{};
 const char* required[]={VK_KHR_SWAPCHAIN_EXTENSION_NAME};VkPhysicalDeviceFeatures features{};
 if(neg.create_device2)negotiated=neg.create_device2(&ctx,api.instance,gpu,surface,vkGetInstanceProcAddr,wrap,nullptr);
 else if(neg.create_device)negotiated=neg.create_device(&ctx,api.instance,gpu,surface,vkGetInstanceProcAddr,required,1,nullptr,0,&features);
 if(!negotiated)return false;
 api.gpu=ctx.gpu;api.device=ctx.device;api.queue=ctx.queue;api.queue_index=ctx.queue_family_index;
 if(!api.device||!api.queue||!api.gpu)return false;
 VkCommandPoolCreateInfo pc{VK_STRUCTURE_TYPE_COMMAND_POOL_CREATE_INFO};
 pc.flags=VK_COMMAND_POOL_CREATE_RESET_COMMAND_BUFFER_BIT;pc.queueFamilyIndex=api.queue_index;
 if(vkCreateCommandPool(api.device,&pc,nullptr,&pool)!=VK_SUCCESS)return false;
 for(auto& s:slots){
  VkCommandBufferAllocateInfo ai{VK_STRUCTURE_TYPE_COMMAND_BUFFER_ALLOCATE_INFO};
  ai.commandPool=pool;ai.commandBufferCount=1;ai.level=VK_COMMAND_BUFFER_LEVEL_PRIMARY;
  VkSemaphoreCreateInfo sc{VK_STRUCTURE_TYPE_SEMAPHORE_CREATE_INFO};
  VkFenceCreateInfo fc{VK_STRUCTURE_TYPE_FENCE_CREATE_INFO};fc.flags=VK_FENCE_CREATE_SIGNALED_BIT;
  if(vkAllocateCommandBuffers(api.device,&ai,&s.cmd)!=VK_SUCCESS||
     vkCreateSemaphore(api.device,&sc,nullptr,&s.acquired)!=VK_SUCCESS||
     vkCreateFence(api.device,&fc,nullptr,&s.fence)!=VK_SUCCESS)return false;
 }
 return true;
}
static void dropChain(){
 if(api.device)vkDeviceWaitIdle(api.device);
 for(auto s:finished)if(s)vkDestroySemaphore(api.device,s,nullptr);
 finished.clear();images.clear();
 if(chain)vkDestroySwapchainKHR(api.device,chain,nullptr);
 chain=VK_NULL_HANDLE;
}
static bool buildChain(){
 VkBool32 support=0;VkSurfaceCapabilitiesKHR cap{};
 if(vkGetPhysicalDeviceSurfaceSupportKHR(api.gpu,api.queue_index,surface,&support)!=VK_SUCCESS||!support||
    vkGetPhysicalDeviceSurfaceCapabilitiesKHR(api.gpu,surface,&cap)!=VK_SUCCESS||!(cap.supportedUsageFlags&VK_IMAGE_USAGE_TRANSFER_DST_BIT))return false;
 uint32_t n=0;
 if(vkGetPhysicalDeviceSurfaceFormatsKHR(api.gpu,surface,&n,nullptr)!=VK_SUCCESS||!n)return false;
 vector<VkSurfaceFormatKHR> formats(n);
 if(vkGetPhysicalDeviceSurfaceFormatsKHR(api.gpu,surface,&n,formats.data())!=VK_SUCCESS)return false;
 VkSwapchainCreateInfoKHR ci{VK_STRUCTURE_TYPE_SWAPCHAIN_CREATE_INFO_KHR};
 for(auto f:formats){
  if(f.format!=VK_FORMAT_R8G8B8A8_UNORM&&f.format!=VK_FORMAT_B8G8R8A8_UNORM)continue;
  VkFormatProperties props;vkGetPhysicalDeviceFormatProperties(api.gpu,f.format,&props);
  if(props.optimalTilingFeatures&VK_FORMAT_FEATURE_BLIT_DST_BIT){ci.imageFormat=f.format;ci.imageColorSpace=f.colorSpace;break;}
 }
 if(!ci.imageFormat)return false;
 ci.surface=surface;ci.minImageCount=max(2u,cap.minImageCount);
 if(cap.maxImageCount)ci.minImageCount=min(ci.minImageCount,cap.maxImageCount);
 extent=cap.currentExtent;
 if(extent.width==UINT32_MAX)extent={clamp(960u,cap.minImageExtent.width,cap.maxImageExtent.width),clamp(540u,cap.minImageExtent.height,cap.maxImageExtent.height)};
 if(!extent.width||!extent.height)return false;
 ci.imageExtent=extent;ci.imageArrayLayers=1;ci.imageUsage=VK_IMAGE_USAGE_TRANSFER_DST_BIT;
 ci.imageSharingMode=VK_SHARING_MODE_EXCLUSIVE;ci.preTransform=cap.currentTransform;
 ci.compositeAlpha=(VkCompositeAlphaFlagBitsKHR)(cap.supportedCompositeAlpha&-cap.supportedCompositeAlpha);
 ci.presentMode=VK_PRESENT_MODE_FIFO_KHR;ci.clipped=VK_TRUE;
 if(vkCreateSwapchainKHR(api.device,&ci,nullptr,&chain)!=VK_SUCCESS||
 vkGetSwapchainImagesKHR(api.device,chain,&n,nullptr)!=VK_SUCCESS||!n)return false;
 images.resize(n);finished.resize(n);
 if(vkGetSwapchainImagesKHR(api.device,chain,&n,images.data())!=VK_SUCCESS)return false;
 VkSemaphoreCreateInfo sc{VK_STRUCTURE_TYPE_SEMAPHORE_CREATE_INFO};
 for(auto& s:finished)if(vkCreateSemaphore(api.device,&sc,nullptr,&s)!=VK_SUCCESS)return false;
 return true;
}
static void barrier(VkCommandBuffer c,VkImage image,VkImageLayout before,VkImageLayout after,VkAccessFlags reads,VkAccessFlags writes){
 VkImageMemoryBarrier b{VK_STRUCTURE_TYPE_IMAGE_MEMORY_BARRIER};
 b.srcAccessMask=reads;b.dstAccessMask=writes;b.oldLayout=before;b.newLayout=after;
 b.srcQueueFamilyIndex=b.dstQueueFamilyIndex=VK_QUEUE_FAMILY_IGNORED;
 b.image=image;b.subresourceRange={VK_IMAGE_ASPECT_COLOR_BIT,0,1,0,1};
 vkCmdPipelineBarrier(c,VK_PIPELINE_STAGE_ALL_COMMANDS_BIT,VK_PIPELINE_STAGE_ALL_COMMANDS_BIT,0,0,nullptr,0,nullptr,1,&b);
}
static bool present(unsigned w,unsigned h){
 lock_guard<recursive_mutex> g(gate);
 if(!src.create_info.image||!w||!h)return true;
 if(error||!chain||!waitSlot())return false;
 // Tela girou (retrato->paisagem): a swapchain velha mantém o tamanho
 // vertical e a imagem fica em pé com os controles deitados. Refaz.
 VkSurfaceCapabilitiesKHR cap{};
 if(vkGetPhysicalDeviceSurfaceCapabilitiesKHR(api.gpu,surface,&cap)==VK_SUCCESS&&
    cap.currentExtent.width!=UINT32_MAX&&
    (cap.currentExtent.width!=extent.width||cap.currentExtent.height!=extent.height)){
  dropChain();if(!buildChain())return false;
 }
 auto& s=slots[indexNow];uint32_t ix=0;
 auto acquire=[&](){return vkAcquireNextImageKHR(api.device,chain,timeoutNs,s.acquired,VK_NULL_HANDLE,&ix);};
 auto res=acquire();
 if(res==VK_ERROR_OUT_OF_DATE_KHR){dropChain();if(!buildChain())return false;res=acquire();}
 if(res!=VK_SUCCESS&&res!=VK_SUBOPTIMAL_KHR)return false;
 auto cmd=s.cmd;auto dst=images[ix],from=src.create_info.image;
 VkCommandBufferBeginInfo bi{VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO};bi.flags=VK_COMMAND_BUFFER_USAGE_ONE_TIME_SUBMIT_BIT;
 if(vkResetCommandBuffer(cmd,0)!=VK_SUCCESS||vkBeginCommandBuffer(cmd,&bi)!=VK_SUCCESS)return false;
 barrier(cmd,from,src.image_layout,VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL,VK_ACCESS_MEMORY_WRITE_BIT,VK_ACCESS_TRANSFER_READ_BIT);
 barrier(cmd,dst,VK_IMAGE_LAYOUT_UNDEFINED,VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL,0,VK_ACCESS_TRANSFER_WRITE_BIT);
 VkClearColorValue black{{0,0,0,1}};VkImageSubresourceRange range{VK_IMAGE_ASPECT_COLOR_BIT,0,1,0,1};
 vkCmdClearColorImage(cmd,dst,VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL,&black,1,&range);
 barrier(cmd,dst,VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL,VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL,VK_ACCESS_TRANSFER_WRITE_BIT,VK_ACCESS_TRANSFER_WRITE_BIT);
 int width=extent.width,height=extent.height,ax=wide?16:4,ay=wide?9:3;
 int scale=min(width/ax,height/ay),x=(width-ax*scale)/2,y=(height-ay*scale)/2;
 VkImageBlit rect{};rect.srcSubresource=rect.dstSubresource={VK_IMAGE_ASPECT_COLOR_BIT,0,0,1};
 rect.srcOffsets[1]={(int)w,(int)h,1};rect.dstOffsets[0]={x,y,0};rect.dstOffsets[1]={x+ax*scale,y+ay*scale,1};
 vkCmdBlitImage(cmd,from,VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL,dst,VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL,1,&rect,VK_FILTER_NEAREST);
 barrier(cmd,from,VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL,src.image_layout,VK_ACCESS_TRANSFER_READ_BIT,VK_ACCESS_MEMORY_READ_BIT|VK_ACCESS_MEMORY_WRITE_BIT);
 barrier(cmd,dst,VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL,VK_IMAGE_LAYOUT_PRESENT_SRC_KHR,VK_ACCESS_TRANSFER_WRITE_BIT,0);
 if(vkEndCommandBuffer(cmd)!=VK_SUCCESS)return false;
 if(!pending.empty())waits.clear();
 pending.push_back(cmd);waits.push_back(s.acquired);
 vector<VkPipelineStageFlags> stages(waits.size(),VK_PIPELINE_STAGE_ALL_COMMANDS_BIT);
 VkSemaphore sems[]={finished[ix],signal};
 VkSubmitInfo sub{VK_STRUCTURE_TYPE_SUBMIT_INFO};sub.commandBufferCount=pending.size();sub.pCommandBuffers=pending.data();
 sub.waitSemaphoreCount=waits.size();sub.pWaitSemaphores=waits.data();sub.pWaitDstStageMask=stages.data();
 sub.signalSemaphoreCount=signal?2:1;sub.pSignalSemaphores=sems;
 if(vkResetFences(api.device,1,&s.fence)!=VK_SUCCESS||vkQueueSubmit(api.queue,1,&sub,s.fence)!=VK_SUCCESS)return false;
 waits.clear();pending.clear();signal=VK_NULL_HANDLE;
 VkPresentInfoKHR pi{VK_STRUCTURE_TYPE_PRESENT_INFO_KHR};
 pi.waitSemaphoreCount=1;pi.pWaitSemaphores=sems;pi.swapchainCount=1;pi.pSwapchains=&chain;pi.pImageIndices=&ix;
 res=vkQueuePresentKHR(api.queue,&pi);
 indexNow^=1;
 if(res==VK_ERROR_OUT_OF_DATE_KHR){dropChain();return buildChain();}
 if(res!=VK_SUCCESS&&res!=VK_SUBOPTIMAL_KHR)return false;
 ++count;delivered=true;return true;
}
static bool start(void* window,bool psp){
 wide=psp;callbacks();count=0;
 if(!hw.context_reset||!makeInstance()||!makeSurface(window)||!device()||!buildChain())return false;
 started=true;hw.context_reset();return !error;
}
static bool rebind(void* window){
 lock_guard<recursive_mutex> g(gate);
 dropChain();if(surface)vkDestroySurfaceKHR(api.instance,surface,nullptr);
 surface=VK_NULL_HANDLE;
 return makeSurface(window)&&buildChain();
}
static void stop(){
 if(started&&hw.context_destroy)hw.context_destroy();
 started=false;
 if(negotiated&&neg.destroy_device)neg.destroy_device();
 dropChain();
 for(auto& s:slots){
  if(s.acquired)vkDestroySemaphore(api.device,s.acquired,nullptr);
  if(s.fence)vkDestroyFence(api.device,s.fence,nullptr);s={};
 }
 if(pool)vkDestroyCommandPool(api.device,pool,nullptr);
 pool=VK_NULL_HANDLE;
}
static void release(){
 if(api.device)vkDestroyDevice(api.device,nullptr);
 if(surface)vkDestroySurfaceKHR(api.instance,surface,nullptr);
 if(api.instance)vkDestroyInstance(api.instance,nullptr);
 surface=VK_NULL_HANDLE;api={};neg={};hw={};negotiated=enabled=false;
 waits.clear();pending.clear();src={};indexNow=0;error=false;delivered=false;signal=VK_NULL_HANDLE;
}
}
