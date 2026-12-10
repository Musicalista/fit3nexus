#ifndef NEXUS_KEYS_H
#define NEXUS_KEYS_H
/* RAM-only UTF-8 draft for the native watch app. */
typedef struct { char text[101]; unsigned n; } Draft;
static inline void draft_clear(Draft *d){d->n=0;d->text[0]=0;}
static inline int draft_add(Draft *d,unsigned c){unsigned char b[4];unsigned n;if(c<32||c==127||c>0x10ffff||(c>=0xd800&&c<=0xdfff))return 0;if(c<128){b[0]=c;n=1;}else if(c<2048){b[0]=192|(c>>6);b[1]=128|(c&63);n=2;}else if(c<65536){b[0]=224|(c>>12);b[1]=128|((c>>6)&63);b[2]=128|(c&63);n=3;}else{b[0]=240|(c>>18);b[1]=128|((c>>12)&63);b[2]=128|((c>>6)&63);b[3]=128|(c&63);n=4;}if(d->n+n>100)return 0;for(unsigned i=0;i<n;i++)d->text[d->n++]=(char)b[i];d->text[d->n]=0;return 1;}
static inline void draft_erase(Draft *d){if(!d->n)return;do{d->n--;}while(d->n&&((unsigned char)d->text[d->n]&192)==128);d->text[d->n]=0;}
#endif
