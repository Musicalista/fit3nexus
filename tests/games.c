#include <assert.h>
#include <stdio.h>
#include "../watch/games/logic.h"
int main(void){Game g;snake_start(&g,3);assert(g.len==3&&!snake_has(&g,g.food,g.len));g.food=28;snake_step(&g,1);assert(g.len==4&&g.score==1);snake_step(&g,3);assert(g.body[0]==29);for(int i=0;i<8;i++)snake_step(&g,1);assert(g.over);clear_game(&g,4);g.cell[0]=g.cell[1]=g.cell[2]=g.cell[3]=2;assert(tile_move(&g,3));assert(g.cell[0]==4&&g.cell[1]==4&&g.score==8);clear_game(&g,4);tic_move(&g,0);tic_move(&g,3);tic_move(&g,1);tic_move(&g,4);tic_move(&g,2);assert(g.over==1);tic_move(&g,8);assert(!g.cell[8]);clear_game(&g,1);g.x=3;g.y=6;g.paddle=4;pong_step(&g);assert(g.score==1&&g.dy==-1);g.x=0;g.y=6;g.dx=1;g.dy=1;g.paddle=6;pong_step(&g);assert(g.over);puts("Games: 10 assertions passed");return 0;}
