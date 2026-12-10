/* Original LVGL adapter for the published AZA3 SDK. Requires upstream ui.h. */
#include "ui.h"
#include "nexus_logic.h"
#if GAME==1 || GAME==4
#define DIM 8
#elif GAME==2
#define DIM 4
#else
#define DIM 3
#endif
typedef struct {Game g;lv_obj_t *cells[64],*labels[64],*keys[5],*info;lv_timer_t *timer;char cache[64][TXT_MAX],status[TXT_MAX];} Nexus;
static void render(Nexus *s){Game *g=&s->g;for(int i=0;i<DIM*DIM;i++){int v=0;u16 c=C_CARD;char str[TXT_MAX];str[0]=0;
#if GAME==1
 if(i==g->food)c=C_WARN;else if(snake_has(g,i,g->len))c=C_A;
#elif GAME==2
 v=g->cell[i];if(v){c=v<=4?C_BTN:v<=16?C_WIN:C_B;putn(str,(u32)v,1);}
#elif GAME==3
 v=g->cell[i];if(v){c=v==1?C_WIN:C_BTN;put(str,v==1?"X":"O");}
#else
 if(i==g->y*8+g->x)c=C_WHITE;else if(i/8==7&&i%8>=g->paddle-1&&i%8<=g->paddle+1)c=C_A;
#endif
 (void)v;set_bg_color(s->cells[i],c);if(s->labels[i])set_txt(s->labels[i],s->cache[i],str);}
 char b[TXT_MAX];
#if GAME==3
 put(b,g->over==3?"Draw":g->over==1?"X wins":g->over==2?"O wins":g->turn==1?"X turn":"O turn");
#else
 if(g->over)put(b,"Game over - Reset");else putn(put(b,"Score: "),(u32)g->score,1);
#endif
 set_txt(s->info,s->status,b);}
static void reset(Nexus *s){unsigned seed=lv_tick_get();
#if GAME==1
 snake_start(&s->g,seed);
#elif GAME==2
 tile_start(&s->g,seed);
#else
 clear_game(&s->g,seed);
#endif
 render(s);}
static void clicked(lv_event_t *e){if(lv_event_get_code(e)!=EV_CLICKED)return;Nexus *s=lv_event_get_user_data(e);lv_obj_t *t=lv_event_get_target(e);if(t==s->keys[4]){reset(s);return;}if(s->g.over)return;
#if GAME==3
 for(int i=0;i<9;i++)if(t==s->cells[i]){tic_move(&s->g,i);break;}
#else
 for(int i=0;i<4;i++)if(t==s->keys[i]){
#if GAME==1
 snake_step(&s->g,i);
#elif GAME==2
 tile_move(&s->g,i);
#else
 if(i==3&&s->g.paddle>1)s->g.paddle--;if(i==1&&s->g.paddle<6)s->g.paddle++;
#endif
 break;}
#endif
 render(s);}
#if GAME==4
static void tick(lv_timer_t *t){Nexus *s=timer_user_data(t);if(!s->g.over){pong_step(&s->g);render(s);}}
#endif
static void *create(lv_obj_t *root){Nexus *s=app_malloc(sizeof *s);if(!s)return 0;fill8(s,0,sizeof *s);s->info=mk_text(root,0,3,256,FT_SMALL,C_WHITE,ALIGN_CENTER,"");int z=240/DIM;for(int i=0;i<DIM*DIM;i++){s->cells[i]=mk_box(root,8+(i%DIM)*z,37+(i/DIM)*z,z-2,z-2,3,C_CARD);
#if GAME==2 || GAME==3
 s->labels[i]=mk_text(s->cells[i],0,z/3,z-2,FT_SMALL,C_WHITE,ALIGN_CENTER,"");
#endif
#if GAME==3
 lv_obj_add_event_cb(s->cells[i],clicked,0,s);
#endif
 }
#if GAME==1 || GAME==2
 s->keys[0]=mk_pill(root,4,280,60,"U",0,clicked,s);s->keys[1]=mk_pill(root,68,280,60,"R",0,clicked,s);s->keys[2]=mk_pill(root,132,280,60,"D",0,clicked,s);s->keys[3]=mk_pill(root,196,280,56,"L",0,clicked,s);
#elif GAME==4
 s->keys[3]=mk_pill(root,5,280,120,"Left",0,clicked,s);s->keys[1]=mk_pill(root,131,280,120,"Right",0,clicked,s);s->timer=lv_timer_create(tick,300,s);
#endif
 s->keys[4]=mk_pill(root,48,342,160,"Reset",0,clicked,s);reset(s);return s;}
static int back(void *st){(void)st;return 0;}
static void destroy(void *st){Nexus *s=st;if(s->timer)lv_timer_del(s->timer);app_free(s);}
