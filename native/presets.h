#pragma once
#include <cctype>
struct Territory {const char* region;const char* standard;};
inline Territory territory(const std::vector<unsigned char>& data){
    std::string code;
    if(data.size()>=512)for(int i=496;i<512;i++){
        int c=std::toupper(data[i]);
        if(!c)break;
        if(c!=' ')code+=char(c);
    }
    unsigned mask=0;
    if(code=="JAPAN")mask=1;
    else if(code=="EUROPE")mask=8;
    else if(code=="USA")mask=4;
    else if(code.size()==1&&std::isxdigit(code[0])&&code!="E")
        mask=std::isdigit(code[0])?code[0]-'0':10+code[0]-'A';
    else for(char c:code){
        if(c=='J')mask|=1;
        else if(c=='U')mask|=4;
        else if(c=='E')mask|=8;
        else {mask=0;break;}
    }
    if(mask&4)return {"elsewhere","ntsc"};
    if(mask&8)return {"elsewhere","pal"};
    if(mask&1)return {"japan","ntsc"};
    return {"elsewhere","ntsc"};
}
static bool europeanMvs=false;
static bool neoCd=false;
static bool neoAes=false;
static bool neoCdZ=true;
static Territory mdRegion={"elsewhere","ntsc"};
static int gbModel=0; // 1=GB 2=GBC 3=GBA (prateleira Game Boy)
static int atariMachine=0;
static int smsModel=0; // 0=SMS 1=GG 2=SG-1000
static bool mdCd=false; // 0=2600 1=5200 2=7800 3=800 4=Lynx 5=Jaguar 6=ST
static const char* preset(const char* key){
    if(!strcmp(key,"atari800_system"))return atariMachine==1?"Atari 5200 Super System":"800XL (64K)";
    if(!strcmp(key,"mgba_gb_model"))return gbModel==1?"Game Boy":gbModel==2?"Game Boy Color":gbModel==3?"Game Boy Advance":"Autodetect";
    if(!strcmp(key,"geolith_region"))return europeanMvs?"eu":"us";
    if(!strcmp(key,"geolith_system_type"))return neoAes?"aes":"mvs";
    if(!strcmp(key,"geolith_cd_system_type"))return neoCdZ?"cdz":"cd_top";
    if(!strcmp(key,"clownmdemu_overseas_region"))return mdRegion.region;
    if(!strcmp(key,"clownmdemu_tv_standard"))return mdRegion.standard;
    if(!strcmp(key,"clownmdemu_cd_addon"))return mdCd?"enabled":"disabled";
    if(!strcmp(key,"gearsystem_system"))return smsModel==1?"Game Gear":smsModel==2?"SG-1000 II":"Master System / Mark III";
    if(!strcmp(key,"parallel-n64-angrylion-multithread"))return sysconf(_SC_NPROCESSORS_ONLN)>=4?"2":"off";
    static const char* const values[][2]={
        // Conferidos contra as chaves reais dos binários (strings): o
        // melonds_opengl_renderer antigo não existe neste núcleo e saiu.
        // DS: melonDS DS atual (GPLv3) — JIT, renderer threaded,
        // OpenGL 2x com retorno do próprio núcleo pra software,
        // DSi automático e microfone (botão segura = sopro).
        {"melonds_touch_mode","touch"},
        {"melonds_boot_mode","direct"},
        {"melonds_console_mode","auto"},
        {"melonds_jit_enable","enabled"},
        {"melonds_threaded_renderer","enabled"},
        {"melonds_render_mode","opengl"},
        {"melonds_opengl_resolution","2"},
        {"melonds_mic_input","blow"},
        {"melonds_mic_input_active","hold"},
        {"melonds_screen_layout1","top-bottom"},
        {"melonds_screen_gap","0"},
        // 3DS: Azahar (GPLv2, sucessor ativo do Citra) — Vulkan
        // padrão dinâmico, 2x, cache de shader em disco, SD virtual.
        {"citra_enable_touch_touchscreen","enabled"},
        {"citra_layout_option","Default Top-Bottom Screen"},
        {"citra_use_libretro_save_path","LibRetro Default"},
        {"citra_use_disk_shader_cache","enabled"},
        {"citra_use_virtual_sd","enabled"},
        {"citra_use_cpu_jit","enabled"},
        {"citra_use_shader_jit","enabled"},
        {"citra_use_hw_shader","enabled"},
        {"citra_resolution_factor","2x (800x480)"},
        {"reicast_internal_resolution","1280x960"},
        {"reicast_per_content_vmus","enabled"},
        {"reicast_linked_vmu_storage","disabled"},
        {"reicast_device_port1_slot1","VMU"},
        {"reicast_digital_triggers","disabled"},
        // Arcade moderno: thread do motor ligada, ritmo pelo frontend,
        // estado automático do próprio jogo, rotação interna (a tela da
        // Arena só encaixa a proporção), analógico com folga pequena.
        {"mame_thread_mode","enabled"},
        {"mame_throttle","disabled"},
        {"mame_auto_save","disabled"},
        {"mame_saves","game"},
        {"mame_rotation_mode","internal"},
        {"mame_joystick_deadzone","0.10"},
        {"mame_joystick_saturation","0.85"},
        {"mame_joystick_threshold","0.30"},
        {"mame_buttons_profiles","enabled"},
        {"mame_mouse_enable","enabled"},
        {"mame_softlists_enable","enabled"},
        {"mame_softlists_auto_media","enabled"},
        {"bsnes_region","auto"},
        {"bsnes_superfx_overclock","100%"},
        {"bsnes_violate_accuracy","enabled"}, // sem isto o núcleo ignora HLE/overclock escolhidos
        {"bsnes_crop_overscan","disabled"},
        {"bsnes_gamma_ramp","disabled"},
        {"bsnes_chip_hle","HLE"},
        {"parallel-n64-gfxplugin","gliden64"},
        {"parallel-n64-rspplugin","parallel"},
        {"parallel-n64-cpucore","cached interpreter"}, // valor com espaço não casa: cai no dynarec (rápido); não "corrigir" isolado
        {"ppsspp_cpu_core","jit"},
        {"ppsspp_fast_memory","enabled"},
        {"ppsspp_internal_resolution","960x544"},
        {"ppsspp_frameskip","0"},
        {"ppsspp_auto_frameskip","disabled"},
        {"clownmdemu_input_protocol","standard"},
        {"clownmdemu_lowpass_filter","enabled"},
        {"clownmdemu_ladder_effect","enabled"},
        {"clownmdemu_widescreen_tiles","0"},
        {"gearsystem_region","Auto"},
        {"gearsystem_timing","Auto"},
        {"gearsystem_mapper","Auto"},
        {"gearsystem_ym2413","Auto"},
        {"gearsystem_aspect_ratio","4:3 DAR"},
        {"gearsystem_bios_sms","Enabled"},{"gearsystem_bios_gg","Enabled"},
        {"gearsystem_no_sprite_limit","Disabled"},
        {"gearsystem_up_down_allowed","Disabled"},
        {"gearsystem_hide_left_bar","Auto"},
        {"gearsystem_overscan","Disabled"},
        {"stella2014_color_depth","24bit"},
        // Atari completo: 5200/800 com sistema livre embutido (Altirra),
        // 7800 em 24 bits, Lynx com rotação automática (vertical gira
        // sozinho), Jaguar em HLE com boot aberto (budboot MIT) e ST com
        // EmuTOS embutido — BIOS do usuário só melhora, nunca é exigida
        // (menos Lynx, que pede lynxboot.img do usuário).
        {"atari800_os_5200","Auto"},
        {"atari800_os_xl","Auto"},
        {"atari800_basic_version","Auto"},
        {"atari800_vkbd_enabled","enabled"},
        {"atari800_sioaccel","enabled"},
        {"prosystem_color_depth","24bit"},
        {"prosystem_low_pass_filter","enabled"},
        {"prosystem_low_pass_range","60"},
        {"handy_rot","Auto"},
        {"handy_lcd_ghosting","disabled"},
        {"virtualjaguar_bios","HLE (Recommended)"},
        {"virtualjaguar_bios_type","Open (budboot)"},
        {"virtualjaguar_cd_boot_mode","HLE"},
        {"hatarib_machine","ste"},
        {"hatarib_fast_floppy","enabled"},
        {"stella2014_mix_frames","disabled"},
        {"stella2014_low_pass_filter","enabled"},
        {"stella2014_low_pass_range","60"},
        // PS2 (Arena Disco 64): padrões no espírito do padrão enviado
        // pelo dan — BIOS obrigatória do usuário, boot rápido, renderer
        // Vulkan (OpenGL ES alternativo) e resolução interna 1x, com
        // ajustes por jogo da base de compatibilidade do próprio motor.
        // Renderer/upscale são dinâmicos (perfil), ver multi.cpp.
        {"armsx2_bios","auto"},
        {"armsx2_fast_boot","enabled"},
        {"armsx2_aspect_ratio","Auto 4:3/3:2"},
        {"armsx2_widescreen_patches","disabled"},
        {"armsx2_no_interlacing_patches","disabled"},
        {"armsx2_ee_cycle_rate","100%"},
        {"armsx2_ee_cycle_skip","disabled"},
        {"armsx2_instant_vu1","enabled"},
        {"armsx2_vu1_thread","auto"},
        {"armsx2_blending_accuracy","Basic"},
        {"armsx2_texture_filtering","Bilinear (PS2)"},
        {"armsx2_trilinear_filtering","Automatic"},
        {"armsx2_anisotropic_filtering","0"},
        {"armsx2_mipmapping","enabled"},
        {"armsx2_dithering","Unscaled"},
        {"armsx2_fxaa","disabled"},
        {"armsx2_pcrtc_antiblur","enabled"},
        {"armsx2_deinterlacing","Automatic"},
        {"armsx2_hw_download_mode","Accurate"},
        {"armsx2_cheats","disabled"},
        {"armsx2_multitap","disabled"},
        {"armsx2_show_fps","disabled"},
        {"pcsx_rearmed_region","auto"},
        {"pcsx_rearmed_bios","auto"},
        {"pcsx_rearmed_dithering","enabled"},
        {"pcsx_rearmed_frameskip_type","disabled"},
        {"pcsx_rearmed_gpu_thread_rendering","auto"},
        {"pcsx_rearmed_neon_enhancement_enable","disabled"},
        {"pcsx_rearmed_neon_interlace_enable_v2","auto"},
        {"pcsx_rearmed_spu_interpolation","gaussian"},
        {"pcsx_rearmed_spu_thread","disabled"},
        {"pcsx_rearmed_show_overscan","disabled"},
        {"pcsx_rearmed_memcard1","libretro"},
        {"pcsx_rearmed_memcard2","libretro"},
        {"mgba_use_bios","OFF"},
        {"mgba_skip_bios","ON"},
        {"mgba_frameskip","disabled"},
        {"mgba_audio_low_pass_filter","disabled"},
        {"mgba_allow_opposing_directions","no"},
        {"geolith_region","us"},
        {"geolith_aspect","4:3"},
        {"geolith_overscan_t","0"},
        {"geolith_overscan_b","0"},
        {"geolith_overscan_l","0"},
        {"geolith_overscan_r","0"},
    };
    for(auto& opt:values)if(!strcmp(key,opt[0]))return opt[1];
    return nullptr;
}
