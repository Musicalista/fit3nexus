#include <assert.h>
#include <string.h>
#include <stdio.h>
#include "../watch/keyboard/nexus_keys.h"
int main(void){Draft d;draft_clear(&d);assert(d.n==0);assert(draft_add(&d,'a'));assert(draft_add(&d,227));assert(draft_add(&d,0x1f600));assert(d.n==7);assert(!strcmp(d.text,"a\xc3\xa3\xf0\x9f\x98\x80"));draft_erase(&d);assert(d.n==3);draft_erase(&d);assert(d.n==1);draft_erase(&d);draft_erase(&d);assert(!d.n);assert(!draft_add(&d,0xd800));assert(!draft_add(&d,0x110000));assert(!draft_add(&d,10));for(int i=0;i<99;i++)assert(draft_add(&d,'x'));assert(!draft_add(&d,227));assert(d.n==99);assert(draft_add(&d,'z'));assert(!draft_add(&d,'z'));assert(d.text[100]==0);draft_clear(&d);assert(!d.n);puts("Native keyboard: all assertions passed");}
