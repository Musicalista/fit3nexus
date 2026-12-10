#include "ui.h"
#include "nexus_keys.h"
typedef struct { Draft d; lv_obj_t *preview,*keys[30],*erase,*space,*clear; } Keyboard;
static const char *labels[30]={"q","w","e","r","t","y","u","i","o","p","a","s","d","f","g","h","j","k","l","z","x","c","v","b","n","m",",",".","?","!"};
static void update(Keyboard *s){lv_label_set_text(s->preview,s->d.text);}
static void click(lv_event_t *e){if(lv_event_get_code(e)!=EV_CLICKED)return;Keyboard *s=lv_event_get_user_data(e);lv_obj_t *t=lv_event_get_target(e);if(t==s->erase)draft_erase(&s->d);else if(t==s->space)draft_add(&s->d,' ');else if(t==s->clear)draft_clear(&s->d);else for(unsigned i=0;i<30;i++)if(t==s->keys[i]){draft_add(&s->d,(unsigned char)labels[i][0]);break;}update(s);}
static void *create(lv_obj_t *root){Keyboard *s=app_malloc(sizeof *s);if(!s)return 0;fill8(s,0,sizeof *s);s->preview=mk_text(root,8,8,240,FT_SMALL,C_WHITE,ALIGN_CENTER,"");for(unsigned i=0;i<30;i++)s->keys[i]=mk_pill(root,4+(i%6)*42,85+(i/6)*43,40,labels[i],0,click,s);s->erase=mk_pill(root,4,310,78,"Del",0,click,s);s->space=mk_pill(root,85,310,85,"Space",0,click,s);s->clear=mk_pill(root,173,310,79,"Clear",0,click,s);return s;}
static int back(void *st){(void)st;return 0;}
static void destroy(void *st){app_free(st);}
APP_EXPORT(nexus_keyboard,"Keyboard",0,create,back,destroy)
