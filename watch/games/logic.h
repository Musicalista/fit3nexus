#ifndef NEXUS_GAME_LOGIC
#define NEXUS_GAME_LOGIC
/* Original game rules; no firmware calls, globals, allocation or storage. */
typedef struct { unsigned rng; int cell[64],body[64],len,dir,food,score,over,turn,x,y,dx,dy,paddle; } Game;
static inline unsigned random_next(Game *g){g->rng=g->rng*1664525u+1013904223u;return g->rng>>16;}
static inline void clear_game(Game *g,unsigned seed){g->rng=seed;for(int i=0;i<64;i++){g->cell[i]=0;g->body[i]=0;}g->len=0;g->dir=1;g->food=-1;g->score=0;g->over=0;g->turn=1;g->x=3;g->y=3;g->dx=1;g->dy=1;g->paddle=3;}
static inline int snake_has(Game *g,int p,int n){for(int i=0;i<n;i++)if(g->body[i]==p)return 1;return 0;}
static inline void snake_food(Game *g){if(g->len==64){g->over=1;g->food=-1;return;}int p=random_next(g)%64;for(int i=0;i<64;i++){int q=(p+i)%64;if(!snake_has(g,q,g->len)){g->food=q;return;}}}
static inline void snake_start(Game *g,unsigned seed){clear_game(g,seed);g->len=3;g->body[0]=27;g->body[1]=26;g->body[2]=25;snake_food(g);}
static inline void snake_step(Game *g,int d){if(g->over)return;if(d>=0&&d<4&&((d+2)%4)!=g->dir)g->dir=d;int p=g->body[0],x=p%8,y=p/8;if(g->dir==0)y--;if(g->dir==1)x++;if(g->dir==2)y++;if(g->dir==3)x--;if(x<0||x>7||y<0||y>7){g->over=1;return;}p=y*8+x;int eat=p==g->food;if(snake_has(g,p,g->len-(eat?0:1))){g->over=1;return;}if(eat){g->len++;g->score++;}for(int i=g->len-1;i>0;i--)g->body[i]=g->body[i-1];g->body[0]=p;if(eat)snake_food(g);}
static inline void tile_spawn(Game *g){int n=0;for(int i=0;i<16;i++)if(!g->cell[i])n++;if(!n)return;int k=random_next(g)%n;for(int i=0;i<16;i++)if(!g->cell[i]&&k--==0){g->cell[i]=2;return;}}
static inline void tile_start(Game *g,unsigned seed){clear_game(g,seed);tile_spawn(g);tile_spawn(g);}
static inline int tile_idx(int d,int line,int i){if(d==0)return i*4+line;if(d==1)return line*4+3-i;if(d==2)return (3-i)*4+line;return line*4+i;}
static inline int tile_move(Game *g,int d){if(g->over||d<0||d>3)return 0;int changed=0;for(int l=0;l<4;l++){int a[4],b[4]={0,0,0,0},n=0,k=0;for(int i=0;i<4;i++){int v=g->cell[tile_idx(d,l,i)];if(v)a[n++]=v;}for(int i=0;i<n;i++){int v=a[i];if(i+1<n&&v==a[i+1]&&v<32768){v*=2;g->score+=v;i++;}b[k++]=v;}for(int i=0;i<4;i++){int p=tile_idx(d,l,i);if(g->cell[p]!=b[i])changed=1;g->cell[p]=b[i];}}if(changed)tile_spawn(g);int can=0;for(int i=0;i<16;i++){int v=g->cell[i];if(!v||(v<32768&&((i%4<3&&v==g->cell[i+1])||(i<12&&v==g->cell[i+4]))))can=1;}g->over=!can;return changed;}
static inline void tic_move(Game *g,int p){if(g->over||p<0||p>=9||g->cell[p])return;g->cell[p]=g->turn;for(int i=0;i<3;i++){if((g->cell[i*3]==g->turn&&g->cell[i*3+1]==g->turn&&g->cell[i*3+2]==g->turn)||(g->cell[i]==g->turn&&g->cell[i+3]==g->turn&&g->cell[i+6]==g->turn))g->over=g->turn;}if(g->cell[4]==g->turn&&((g->cell[0]==g->turn&&g->cell[8]==g->turn)||(g->cell[2]==g->turn&&g->cell[6]==g->turn)))g->over=g->turn;if(!g->over){int free=0;for(int i=0;i<9;i++)if(!g->cell[i])free++;if(!free)g->over=3;else g->turn=3-g->turn;}}
static inline void pong_step(Game *g){if(g->over)return;if(g->x+g->dx<0||g->x+g->dx>7)g->dx=-g->dx;if(g->y+g->dy<0)g->dy=1;int x=g->x+g->dx,y=g->y+g->dy;if(y==7&&g->dy>0){if(x>=g->paddle-1&&x<=g->paddle+1){g->dy=-1;y=6;g->score++;}else{g->over=1;return;}}g->x=x;g->y=y;}
#endif
