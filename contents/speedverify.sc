__config() -> {'scope' -> 'global'};
global_running = false;
global_msg = 'Idle';
global_normal = 0;
global_fast = 0;
global_one = 0;
global_two = 0;
global_other = 0;
global_i = 0;
global_t = 0;
status() -> str('%s | trial %d, GT %d | delivered normal %d, Speed %d | HP lost 1/2/other = %d/%d/%d',global_msg,global_i,global_t,global_normal,global_fast,global_one,global_two,global_other);
halt() -> (global_running=false; global_msg='Stopped. Current entities left in place'; status());
_finish(reason) -> (global_running=false;global_msg=reason;print(player('all'),status());false);
_at(dx,dy,dz) -> str('%d %d %d',global_x+dx,global_y+dy,global_z+dz);
_read(dx,dy,dz) -> block(global_x+dx,global_y+dy,global_z+dz);
_check(dx,dy,dz,kind) -> (
 tile=_read(dx,dy,dz);
 name=str(tile);
 if(kind=='powered_rail',name=='powered_rail'||name=='minecraft:powered_rail',
 (name=='rail'||name=='minecraft:rail') && str(get(block_state(tile),'waterlogged'))=='true')
);
_seen(dx,dy,dz) -> _at(dx,dy,dz)+'; found '+str(block_state(_read(dx,dy,dz)));
_wet() -> _check(0,0,0,'rail[waterlogged=true]');
start(ax,ay,az,count,gap) -> (
 if(global_running,return('Already running'));
 if(gap<350 || count<1,return('Use gap >=350 and count >=1'));
 if(length(entity_selector('@e[tag=sd6trial]'))>0,return('Remove leftover sd6trial entities first'));
 global_x=floor(ax);global_y=floor(ay);global_z=floor(az);
 if(!_wet(),return('Expected waterlogged rail at '+_seen(0,0,0)));
 if(!_check(-3,1,0,'powered_rail'),return('Expected input powered rail at '+_seen(-3,1,0)));
 if(!_check(2,2,2,'powered_rail'),return('Expected normal exit powered rail at '+_seen(2,2,2)));
 if(!_check(4,2,2,'powered_rail'),return('Expected Speed exit powered rail at '+_seen(4,2,2)));
 global_n=floor(count);global_gap=floor(gap);global_i=0;global_t=0;
 global_normal=0;global_fast=0;global_one=0;global_two=0;global_other=0;
 global_msg='Running';global_running=true;status()
);
_launch() -> (
 if(!_wet(),return(_finish('FAIL dry or unloaded input')));
 global_i+=1;
 global_speed=if(global_i==1,true,global_i==2,false,rand(1.0)<0.5);global_press=-1;global_drain=-1;global_curve='unset';
 global_msg=if(global_speed,'Running Speed','Running normal');
 global_done=false;global_ejected=false;global_drains=0;global_wet=true;
 if(rand(1.0)<0.5,(
  dummy=spawn('marker',[global_x,global_y,global_z]);
  if(dummy!=null,modify(dummy,'remove'))
 ));
 cmd='execute positioned '+_at(-3,1,0)+' align xyz run summon minecraft:minecart ~0.5 ~0.0625 ~0.5 {Tags:["sd6trial"],Passengers:[{id:"minecraft:spider",Tags:["sd6trial"],PersistenceRequired:1b}]}';
 if(get(run(cmd),0)<=0,return(_finish('FAIL summon')));
 carts=entity_selector('@e[type=minecraft:minecart,tag=sd6trial]');
 mobs=entity_selector('@e[type=minecraft:spider,tag=sd6trial]');
 if(length(carts)!=1 || length(mobs)!=1,return(_finish('FAIL entity count')));
 global_cart=get(carts,0);global_mob=get(mobs,0);
 if(global_speed && get(run('effect give @e[type=minecraft:spider,tag=sd6trial,limit=1] minecraft:speed infinite 0 false'),0)<=0,return(_finish('FAIL effect')));
 if(!_verified(),return(_finish('FAIL effect before launch'))); modify(global_cart,'motion',[0.16+0.04*floor(rand(7)),0,0]);true
);
_verified() -> (
 fx=query(global_mob,'effect','speed');
 if(global_speed,fx!=null && get(fx,0)==0,fx==null)
);
_observe() -> (
 if(!_verified(),return(_finish('FAIL unexpected Speed effect '+str(query(global_mob,'effect','speed')))));
 if(global_t>40 && global_wet && global_drains==0 && number(get(block_state(_read(2,0,-2)),'power'))>0 && global_press<0,global_press=global_t);
 if(global_drains>0 && global_drain<0,global_drain=global_t);
 if(!global_wet && global_curve=='unset',global_curve=str(get(block_state(_read(4,2,1)),'shape')));
 mounted=query(global_mob,'mount')==global_cart;
 if(!mounted,global_ejected=true);
 hp=query(global_mob,'health');
 if(hp<=0,return(_finish('FAIL dead spider')));
 posn=query(global_cart,'pos');
 if(get(posn,2)>global_z+2.65 && get(posn,1)>global_y+1.8,(
  lane=floor(get(posn,0))-global_x;
  if(!global_ejected,return(_finish('FAIL never ejected')));
  if(!mounted,return(_finish('FAIL empty cart')));
  if(lane!=if(global_speed,4,2),return(_finish(if(global_speed,str('FAIL verified Speed I, lane %d, wet plate GT %d, drain GT %d, rail at drain %s',lane,global_press,global_drain,global_curve),'FAIL normal wrong exit'))));
  if(global_speed,global_fast+=1,global_normal+=1);
  if(hp==15,global_one+=1,hp==14,global_two+=1,global_other+=1);
  modify(global_mob,'remove');modify(global_cart,'remove');global_done=true
 ));
 if(!global_done && global_t>=320,_finish('FAIL timeout'))
);
__on_tick() -> (
 if(!global_running,return());
 if(global_t==0,_launch());
 if(!global_running,return());
 wetnow=_wet();
 if(global_wet && !wetnow,global_drains+=1);
 global_wet=wetnow;
 if(global_drains>1,return(_finish('FAIL second drain')));
 if(!global_done,_observe());
 if(!global_running,return());
 global_t+=1;
 if(global_t>=global_gap,(
  if(!global_wet || global_drains!=1,return(_finish('FAIL drain/refill')));
  if(global_i>=global_n,return(_finish('PASS')));
  global_t=0
 ))
);



