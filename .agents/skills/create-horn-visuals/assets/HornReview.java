package com.radaeli.create_horns.showcase;
import net.minecraft.client.*;
import net.minecraft.core.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.*;
import com.radaeli.create_horns.content.HornBlockEntity;
@EventBusSubscriber(modid="create_horns_showcase",value=net.neoforged.api.distmarker.Dist.CLIENT)
public class HornReview {
 static final String ID=System.getProperty("review.id");
 static final String MOUNT=System.getProperty("review.mount");
 static int t,wall;
 static BlockPos b;
 static void camera(ServerPlayer p, double dx,double dy,double dz,double ox,double oy,double oz) {
    if (!"double".equals(MOUNT)) {
      double k = Math.hypot(dx,dz)<1.6 && dy<1 ? 1.25 : .84;
      dx*=k; dy*=k; dz*=k;
      ox=0; oy=0; oz=.5;
    }
    double yaw=Math.toDegrees(Math.atan2(dx,-dz)), pitch=Math.toDegrees(Math.atan2(dy,Math.hypot(dx,dz)));
    p.setDeltaMovement(Vec3.ZERO);
    p.teleportTo(p.serverLevel(),b.getX()+.5+dx+ox,b.getY()+.51+dy+oy-p.getEyeHeight(),b.getZ()+dz+oz,(float)yaw,(float)pitch);
 }
 static void direct(ServerPlayer p,int i){
    ServerLevel l=p.serverLevel();
    if(i==6){
      b=new BlockPos(p.getBlockX(),220,p.getBlockZ());
      l.setDayTime(6000);l.setWeatherParameters(100000,0,false,false);
      p.setGameMode(GameType.SPECTATOR);p.getAbilities().flying=true;p.onUpdateAbilities();
      for(int x=-9;x<=9;x++)for(int z=-10;z<=9;z++){
        l.setBlock(b.offset(x,-2,z),Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(),2);
        if(Math.abs(x)==9||z==-10||z==9)for(int y=-1;y<7;y++)l.setBlock(b.offset(x,y,z),Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(),2);
      }
      for(int x=-2;x<=2;x++)for(int z=-3;z<=2;z++)l.setBlock(b.offset(x,-1,z),Blocks.SMOOTH_QUARTZ.defaultBlockState(),2);
      Direction facing = "up".equals(MOUNT) ? Direction.UP : Direction.NORTH;
      if ("wall".equals(MOUNT)) l.setBlock(b.south(),Blocks.SMOOTH_QUARTZ.defaultBlockState(),2);
      StudioBuilder.placeHornBlock(l,CreateHorns.id(ID),b,facing);
      camera(p,2.1,1.22,-2.48,0,0,-.1);
    }
    switch(i){
      case 88 -> camera(p,0,.01,-2.96,0,0,0);
      case 100 -> camera(p,-2.8,1.05,-1.65,0,0,-.06);
      case 112 -> camera(p,-2.28,1.2,2.45,0,0,.06);
      case 124 -> camera(p,0,.01,2.94,0,0,0);
      case 136 -> camera(p,.01,2.7,0,0,0,0);
      case 148 -> camera(p,-2.39,.04,0,0,0,0);
      case 160 -> camera(p,1.48,.025,-.5,.29,.025,.08);
      case 172 -> camera(p,1.28,.33,-.83,0,.02,-.74);
      case 184 -> camera(p,2.4,.04,0,0,0,0);
      case 196 -> camera(p,2.55,.86,-1.87,0,0,-.08);
      case 322 -> camera(p,-2.62,.59,-1.12,0,0,-.07);
      case 457 -> camera(p,1.28,.025,0,.24,.01,.015);
      case 574 -> camera(p,-1.35,-.085,0,-.18,-.065,-.09); case 221,345,475,592 -> {
        HornBlockEntity be=(HornBlockEntity)l.getBlockEntity(b);
        HornsApi.start(l,be.source(),Vec3.atCenterOf(b),be.definition().id(),be.noteIndex(),be.definition().audioMode()==AudioMode.ONESHOT ? HornTrigger.CLICK : HornTrigger.HELD);
        System.out.println("HORN ON "+i);
      }
      case 273,397,525,643 -> {
        HornBlockEntity be=(HornBlockEntity)l.getBlockEntity(b);
        if(be.definition().audioMode()!=AudioMode.ONESHOT) HornsApi.release(l,be.source(),false);
        System.out.println("HORN OFF "+i);
      }
    }
 }
 @SubscribeEvent public static void run(ClientTickEvent.Post e){
   Minecraft mc=Minecraft.getInstance();
   if(ID==null || ++wall>2800){mc.stop();return;}
   if(mc.getSingleplayerServer()==null || mc.player==null || mc.screen!=null || mc.getOverlay()!=null)return;
   mc.options.hideGui=true;
   int i=++t;
   var server=mc.getSingleplayerServer();
   server.execute(()->direct(server.getPlayerList().getPlayers().getFirst(),i));
   String name=switch(i){
    case 84->"principal";case 97->"frente";case 109->"obliqua";case 121->"traseira";case 133->"costas";case 145->"topo";case 157->"esquerda";case 169->"detalhe1";case 181->"detalhe2";case 193->"direita";default->null;
   };
   if(i>=210&&i<320)name="A"+(i-210);
   if(i>=335&&i<445)name="B"+(i-335);
   if(i>=468&&i<568)name="C"+(i-468);
   if(i>=584&&i<684)name="D"+(i-584); if(name!=null)Screenshot.grab(mc.gameDirectory,name+".png",mc.getMainRenderTarget(),x->{});
   if(t>=703)mc.stop();
 }
}

