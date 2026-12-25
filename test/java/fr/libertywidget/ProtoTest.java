package fr.libertywidget;
import org.junit.Test; import static org.junit.Assert.*;
import java.io.*; import java.util.*;
public class ProtoTest {
  static byte[] hex(String s){String[] p=s.trim().split("\\s+");byte[] b=new byte[p.length];for(int i=0;i<b.length;i++)b[i]=(byte)Integer.parseInt(p[i],16);return b;}
  static byte[] fixture() throws Exception { return hex(new String(ProtoTest.class.getResourceAsStream("/state.hex").readAllBytes()).replaceAll("(?m)^#.*$","")); }
  static byte[] inbound(int cmd, byte[] body){byte[] f=Proto.encode(cmd,body);f[0]=9;f[1]=(byte)0xff;f[4]=1;int s=0;for(int i=0;i<f.length-1;i++)s+=f[i];f[f.length-1]=(byte)s;return f;}
  /** Fake earbuds starting from the real capture; applies 06 81 like the hardware does. */
  static class Fake {
    byte[] body; List<byte[]> got=new ArrayList<>(); ByteArrayOutputStream q=new ByteArrayOutputStream(); int pos=0; boolean refuse;
    Fake() throws Exception {byte[] f=fixture(); body=Arrays.copyOfRange(f,9,f.length-1);}
    void set(int tag,int off,int v){for(int i=0;i+2<=body.length;i+=2+(body[i+1]&255)) if((body[i]&255)==tag) body[i+2+off]=(byte)v;}
    OutputStream out=new OutputStream(){public void write(int b){throw new RuntimeException();} public void write(byte[] p){ write(p,0,p.length);} public void write(byte[] p,int a,int n){
      p=Arrays.copyOfRange(p,a,a+n); got.add(p); int c=(p[5]&255)<<8|p[6]&255;
      q.writeBytes(new byte[]{9,1,(byte)0xff}); q.writeBytes(inbound(0x0103,new byte[]{0x3b,0x63,0x0a}));
      if(c==0x0101) q.writeBytes(inbound(c,body));
      else { if(!refuse){set(36,0,p[9]);set(36,1,p[10]);set(37,0,p[12]);set(38,0,p[14]);} q.writeBytes(inbound(0x0601,new byte[]{p[9],0,0,5,1,1,0})); q.writeBytes(inbound(c,new byte[0])); } }};
    InputStream in=new InputStream(){public int read(){byte[] a=q.toByteArray();return pos<a.length?a[pos++]&255:-1;}};
  }
  @Test public void realCapture() throws Exception { Proto.Frame f=Proto.read(new ByteArrayInputStream(fixture())); assertEquals(0x0101,f.command); Proto.Mode m=Proto.parseMode(f.body); assertEquals(2,m.ambient); assertEquals(5,m.level); assertEquals(0,m.transport);}
  @Test public void bytes(){ assertArrayEquals(hex("08 EE 00 00 00 01 01 0A 00 02"),Proto.encode(0x0101)); assertArrayEquals(hex("08 EE 00 00 00 41 88 0C 00 1D 00 E8"),Proto.encode(0x4188,(byte)0x1d,(byte)0)); }
  @Test public void switches() throws Exception { Fake f=new Fake(); f.set(36,1,2); f.set(37,0,3); f.set(38,0,1);
    assertEquals(0,Proto.apply(f.in,f.out,Proto.ANC)); byte[] p=f.got.get(1); assertArrayEquals(new byte[]{0,2,0,3,17,1,0},Arrays.copyOfRange(p,9,16));
    assertEquals(1,Proto.apply(f.in,f.out,Proto.TRANSPARENCY)); }
  @Test public void readOnlySendsNoChange() throws Exception { Fake f=new Fake(); assertEquals(2,Proto.apply(f.in,f.out,-1)); assertEquals(1,f.got.size()); }
  @Test public void refusalReportsRealMode() throws Exception { Fake f=new Fake(); f.refuse=true; assertEquals(2,Proto.apply(f.in,f.out,0)); }
  @Test(expected=IOException.class) public void closed() throws Exception { Proto.read(new ByteArrayInputStream(new byte[]{9,(byte)255,0})); }
}
