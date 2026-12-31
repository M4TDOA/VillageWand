package villagewand.core;
import java.util.*; import java.nio.file.*; import java.awt.image.BufferedImage; import javax.imageio.ImageIO; import java.io.File;
/** Offline checks: block names, variety, crashes and pictures. */
public class Lab {
    static class Mem implements WorldView { final HashMap<Long,String> m=new HashMap<>(); final Noise n; final double amp; final int sea; final String top;
        Mem(long s,double amp,int sea,String top){n=new Noise(s);this.amp=amp;this.sea=sea;this.top=top;}
        int h(int x,int z){return (int)Math.round(70+n.fbm(x/70.0,z/70.0,4)*amp);}
        public String id(int x,int y,int z){String s=m.get(Plan.key(x,y,z)); return s!=null?Blocks.id(s):Blocks.id(base(x,y,z));}
        String base(int x,int y,int z){int h=h(x,z); return y>h?(y<=sea?"water":"air"):y==h?(h<sea?"sand":top):y>h-4?Terrain.under(top):"stone";}
        String get(int x,int y,int z){String s=m.get(Plan.key(x,y,z)); return s!=null?s:base(x,y,z);}
        public int minY(){return -64;} public int maxY(){return 320;}
        void apply(Plan p){for(Map.Entry<Long,String> e:p.ordered())m.put(e.getKey(),e.getValue());} }
    static void png(int[] px,int w,int h,String f)throws Exception{BufferedImage b=new BufferedImage(w,h,1);b.setRGB(0,0,w,h,px,0,w);ImageIO.write(b,"png",new File(f));}
    static Set<String> ids=new TreeSet<>(), states=new TreeSet<>();
    static void collect(Collection<String> c){for(String s:c){if(s.startsWith("#plant:"))s=s.substring(7);ids.add(Blocks.id(s));states.add(s);}}
    static void view(Mem w,int x,int z,int r,int up,String f,double yaw,double pitch,int W,int H)throws Exception{int lo=1<<30,hi=0;for(int i=-r;i<=r;i+=4)for(int j=-r;j<=r;j+=4){int g=w.h(x+i,z+j);lo=Math.min(lo,g);hi=Math.max(hi,g);}
        png(Raster.render((a,b,c)->{String s=w.get(a,b,c);return s.equals("air")?null:s;},x-r,lo-6,z-r,x+r,hi+up,z+r,W,H,yaw,pitch,0xFF9CC4F0),W,H,f);}
    public static void main(String[] a)throws Exception{ String out=a[0];
        if(a.length>1&&a[1].equals("sheet")){ // one row per style
            int c=9,W=260,H=230; for(int part=0;part<3;part++){BufferedImage b=new BufferedImage(c*W,6*H,1);Rng r=new Rng(5); for(int s=0;s<6;s++)for(int i=0;i<c;i++){int st=part*6+s;Kind[] ks={Kind.COTTAGE,Kind.HOUSE,Kind.HOUSE,Kind.FARMHOUSE,Kind.TOWNHOUSE,Kind.MANOR,Kind.TOWERHOUSE,Kind.BAKERY,Kind.TAVERN};Building.Opt o=new Building.Opt(ks[i],st,1+i%3,st*100+i+7);Blueprint bp=Building.generate(o);b.setRGB(i*W,s*H,W,H,Raster.blueprint(bp,W,H,.6+0*r.d(),0xFF9CC4F0),0,W);} ImageIO.write(b,"png",new File(out+"/styles"+part+".png"));}
            Kind[] ks=Kind.values(); BufferedImage b=new BufferedImage(8*W,5*H,1); for(int i=0;i<ks.length;i++){Blueprint bp=Building.generate(new Building.Opt(ks[i],new int[]{5,0,6,8}[i%4],2,i+40));b.setRGB(i%8*W,i/8*H,W,H,Raster.blueprint(bp,W,H,.6,0xFF9CC4F0),0,W);} ImageIO.write(b,"png",new File(out+"/kinds.png")); return; }
        if(a.length>1&&a[1].equals("village")){ int i=0; for(int s:new int[]{5,2,7,0}){ Mem w=new Mem(3+i,i==1?14:26,i==3?66:58,Style.ALL[s].ground); Plan p=new Plan(w); Village.Opt o=new Village.Opt(); o.style=s;o.radius=44;o.seed=11+i;o.walls=i==0;o.density=4; long t=System.currentTimeMillis(); int n=Village.generate(p,0,72,0,o); System.out.println(Style.ALL[s].name+" buildings="+n+" edits="+p.edits.size()+" ms="+(System.currentTimeMillis()-t)); collect(p.edits.values()); w.apply(p); view(w,0,0,56,34,out+"/village"+i+".png",.6,.7,1500,1100); i++; } return; }
        if(a.length>1&&a[1].equals("land")){ BufferedImage b=new BufferedImage(4*500,4*400,1); for(int op=0;op<12;op++){Mem w=new Mem(op+1,op==9?6:20,op==9?80:50,"grass_block");Plan p=new Plan(w);Terrain.brush(p,0,72,0,op,18,op==5?7:5,op==10?6:0,0,op*77+5);w.apply(p);view(w,0,0,26,op==5?40:16,out+"/t.png",.6,.6,500,400);b.setRGB(op%4*500,op/4*400,500,400,ImageIO.read(new File(out+"/t.png")).getRGB(0,0,500,400,null,0,500),0,500);}
            Mem w=new Mem(4,30,50,"grass_block");Plan p=new Plan(w);Routes.river(p,-40,70,-30,40,70,30,7,3,3,true,5);collect(p.edits.values());w.apply(p);p=new Plan(w);Routes.pave(p,Routes.route(p,-40,70,30,35,70,-35,2,true,3),70,4,Routes.PATH_MIX[4],Style.ALL[5],true,true,8);w.apply(p);collect(p.edits.values());view(w,0,0,45,20,out+"/t.png",.6,.75,1000,400);b.setRGB(0,1200,1000,400,ImageIO.read(new File(out+"/t.png")).getRGB(0,0,1000,400,null,0,1000),0,1000);
            w=new Mem(9,3,50,"grass_block");for(int i=1;i<Trees.TYPES.length;i++){p=new Plan(w);Trees.plant(p,(i-1)%10*12-54,((i-1)/10)*16-8,72,Trees.TYPES[i],1+i%2,i*31);collect(p.edits.values());w.apply(p);}view(w,0,0,62,26,out+"/t.png",0,.45,1000,400);b.setRGB(1000,1200,1000,400,ImageIO.read(new File(out+"/t.png")).getRGB(0,0,1000,400,null,0,1000),0,1000);ImageIO.write(b,"png",new File(out+"/land.png"));return;}
        if(a.length>1&&a[1].equals("hero")){ BufferedImage b=new BufferedImage(10*260,4*240,2); for(int i=0;i<40;i++){Building.Opt o=new Building.Opt(Kind.HOUSE,5,1,i);o.roof=1;b.setRGB(i%10*260,i/10*240,260,240,Raster.blueprint(Building.generate(o),260,240,.7,0xFF9CC4F0),0,260);} ImageIO.write(b,"png",new File(out+"/heroes.png")); if(a.length>2){Building.Opt o=new Building.Opt(Kind.HOUSE,5,1,Integer.parseInt(a[2]));o.roof=1;BufferedImage h=new BufferedImage(120,108,2);h.setRGB(0,0,120,108,Raster.blueprint(Building.generate(o),120,108,.7,0),0,120);ImageIO.write(h,"png",new File(out+"/hero.png"));} return; }
        // fuzz
        Set<Long> uniq=new HashSet<>(); int tot=0; for(Kind k:Kind.values())for(int s=0;s<Style.ALL.length;s++)for(int z=0;z<5;z++)for(int i=0;i<12;i++){Building.Opt o=new Building.Opt(k,s,z,i*977L+3);o.roof=i%Building.ROOFS.length;o.floors=i%5;Blueprint b=Building.generate(o);uniq.add(b.hash());tot++;collect(b.blocks.values());if(b.blocks.isEmpty())throw new RuntimeException("empty "+k);}
        System.out.println("fuzz "+tot+" unique "+uniq.size());
        uniq.clear(); int N=200000; for(int i=0;i<N;i++)uniq.add(Building.generate(new Building.Opt(Kind.HOUSE,0,2,i)).hash()); System.out.println("one kind+style+size: "+N+" seeds -> "+uniq.size()+" distinct");
        collect(Arrays.asList(Routes.PATH_MIX)); for(int st=0;st<Style.ALL.length;st++){Mem w=new Mem(st,20,60,Style.ALL[st].ground);Plan p=new Plan(w);Village.Opt o=new Village.Opt();o.style=st;o.radius=30+st%3*12;o.walls=st%2==0;o.mixed=true;o.seed=st;Village.generate(p,0,70,0,o);collect(p.edits.values());}
        for(String v:new String[]{"1.20.1","1.21.1","26.4.1"}){Set<String> have=new HashSet<>(Files.readAllLines(Paths.get(a[1]+"/blocks_"+v+".txt")));Set<String> miss=new TreeSet<>();for(String i:ids)for(String j:i.split(",")){if(j.isEmpty()||have.contains(j))continue;String q=Blocks.alternative(j);if(q==null||!have.contains(Blocks.id(q))&&!q.equals("air"))miss.add(j);}System.out.println(v+" missing: "+miss);}
        Files.write(Paths.get(out+"/states.txt"),states); System.out.println("states "+states.size());
    }
}
