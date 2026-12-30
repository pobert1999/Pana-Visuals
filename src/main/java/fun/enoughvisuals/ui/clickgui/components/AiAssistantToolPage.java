package fun.enoughvisuals.ui.clickgui.components;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import fun.enoughvisuals.systems.config.ConfigSystem;
import fun.enoughvisuals.systems.modules.api.ModuleManager;
import fun.enoughvisuals.systems.modules.modules.client.CustomTheme;
import fun.enoughvisuals.systems.modules.settings.BooleanSetting;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;
import fun.enoughvisuals.ui.clickgui.MenuScreen;
import fun.enoughvisuals.utils.ai.LocalAiAssistantClient;
import fun.enoughvisuals.utils.font.CustomFontRenderer;
import fun.enoughvisuals.utils.render.RenderUtil;
import fun.enoughvisuals.utils.render.blur.GlassUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class AiAssistantToolPage {
 enum Focus{NONE,ENDPOINT,MODEL,PROMPT}
 record Hit(float x,float y,float w,float h){boolean has(float a,float b){return a>=x&&a<=x+w&&b>=y&&b<=y+h;}}
 private final List<LocalAiAssistantClient.Turn> history=new ArrayList<>();
 private String endpoint="http://127.0.0.1:11434",model="",prompt="",status="Укажи локальную модель.";
 private final List<String> messages=new ArrayList<>();
 private Focus focus=Focus.NONE;
 private JsonObject theme;
 private Hit ep,mo,pr,send,apply;
 private float x,y,w,h,s=1;
 private boolean loaded,busy;
 private int scroll;
 public void activate(){load();if(messages.isEmpty())addMessage("AI: Задай вопрос или попроси подобрать визуальную тему.");}
 public void close(){save();focus=Focus.NONE;}
 public void clearFocus(){focus=Focus.NONE;}
 public void render(GuiGraphicsExtractor g,float x,float y,float w,float h,float s,int mx,int my,float a){
  this.x=x;this.y=y;this.w=w;this.h=h;this.s=s;
  GlassUtil.drawLiquidGlassPanel(g,x,y,w,h,8*s,MenuScreen.CARD_BG&0xFFFFFF,.94f*a,0,.4f*a);
  draw(g,"ЛОКАЛЬНЫЙ ИИ · OLLAMA / LM STUDIO",x+10*s,y+8*s,7*s,MenuScreen.TEXT_WHITE,a);
  float fy=y+28*s,fh=18*s,gap=5*s,ew=(w-3*gap)*.6f;
  ep=new Hit(x+7*s,fy,ew,fh);mo=new Hit(x+7*s+ew+gap,fy,w-ew-3*gap,fh);
  field(g,ep,"http://127.0.0.1:11434",endpoint,focus==Focus.ENDPOINT,a);field(g,mo,"Модель (например qwen2.5:7b)",model,focus==Focus.MODEL,a);
  float cy=fy+fh+6*s,py=y+h-31*s;
  GlassUtil.drawLiquidGlassPanel(g,x+7*s,cy,w-14*s,py-cy-5*s,6*s,MenuScreen.INSET_BG&0xFFFFFF,.84f*a,0,.2f*a);
  int end=Math.max(0,messages.size()-scroll),from=Math.max(0,end-5);
  float maxTextWidth=w-30*s,lineHeight=8*s,messageTop=cy+6*s,messageBottom=py-10*s;
  int lineLimit=Math.max(1,(int)((messageBottom-messageTop)/lineHeight)),drawn=0;
  for(int i=from;i<end&&drawn<lineLimit;i++){
   List<String> wrapped=wrap(messages.get(i),maxTextWidth,5.6f*s);
   for(String line:wrapped){if(drawn>=lineLimit)break;draw(g,line,x+13*s,messageTop+drawn*lineHeight,5.6f*s,MenuScreen.TEXT_GRAY,a);drawn++;}
  }
  if(theme!=null){apply=new Hit(x+w-87*s,cy+3*s,76*s,16*s);button(g,apply,"Применить тему",a);}
  else apply=null;
  pr=new Hit(x+7*s,py,w-88*s,25*s);send=new Hit(x+w-76*s,py,69*s,25*s);
  field(g,pr,"Вопрос или стиль…",prompt,focus==Focus.PROMPT,a);button(g,send,busy?"Жду…":"Отправить",a);
  draw(g,status,x+9*s,y+h-5*s,4.8f*s,MenuScreen.TEXT_DIM,a);
 }
 private List<String> wrap(String value,float maxWidth,float fontSize){
  List<String> lines=new ArrayList<>();StringBuilder line=new StringBuilder();
  for(String word:(value==null?"":value.replace((char)10,' ')).split("\\s+")){
   if(word.isEmpty())continue;
   String candidate=line.length()==0?word:line+" "+word;
   if(line.length()>0&&CustomFontRenderer.getTextWidth(candidate,fontSize,CustomFontRenderer.FontWeight.REGULAR)>maxWidth){lines.add(line.toString());line.setLength(0);}
   if(line.length()>0)line.append(' ');line.append(word);
  }
  if(line.length()>0)lines.add(line.toString());if(lines.isEmpty())lines.add("");return lines;
 }
 private void draw(GuiGraphicsExtractor g,String v,float x,float y,float z,int c,float a){v=CustomFontRenderer.trimToWidth(v,w,z,CustomFontRenderer.FontWeight.REGULAR);CustomFontRenderer.drawText(g,v,x,y,z,RenderUtil.withAlpha(c,a));}
 private void field(GuiGraphicsExtractor g,Hit r,String placeholder,String value,boolean active,float a){
  RenderUtil.drawRoundedRect(g,r.x,r.y,r.w,r.h,4*s,RenderUtil.withAlpha(active?0xFF202A36:0xFF0D131B,a));
  RenderUtil.drawRectOutline(g,r.x,r.y,r.w,r.h,.5f*s,RenderUtil.withAlpha(active?MenuScreen.ACCENT:MenuScreen.STROKE,a));
  draw(g,value.isEmpty()?placeholder:value,r.x+5*s,r.y+6*s,5.2f*s,value.isEmpty()?MenuScreen.TEXT_DIM:MenuScreen.TEXT_GRAY,a);
 }
 private void button(GuiGraphicsExtractor g,Hit r,String label,float a){
  RenderUtil.drawRoundedRect(g,r.x,r.y,r.w,r.h,4*s,RenderUtil.withAlpha(MenuScreen.CARD_HOVER,a));
  RenderUtil.drawRectOutline(g,r.x,r.y,r.w,r.h,.5f*s,RenderUtil.withAlpha(MenuScreen.ACCENT,a));
  draw(g,label,r.x+4*s,r.y+5*s,5*s,MenuScreen.TEXT_WHITE,a);
 }
 public boolean mouseClicked(float a,float b,int btn){
  if(btn!=InputConstants.MOUSE_BUTTON_LEFT)return false;
  if(ep!=null&&ep.has(a,b))focus=Focus.ENDPOINT;else if(mo!=null&&mo.has(a,b))focus=Focus.MODEL;
  else if(pr!=null&&pr.has(a,b))focus=Focus.PROMPT;else if(send!=null&&send.has(a,b))ask();
  else if(apply!=null&&apply.has(a,b))applyTheme();else focus=Focus.NONE;
  return true;
 }
 public boolean mouseScrolled(float a,float b,double d){if(a<x||a>x+w||b<y||b>y+h)return false;scroll=Math.max(0,Math.min(Math.max(0,messages.size()-5),scroll+(int)Math.signum(d)*2));return true;}
 private String value(){return switch(focus){case ENDPOINT->endpoint;case MODEL->model;case PROMPT->prompt;default->"";};}
 private void value(String v){switch(focus){case ENDPOINT->endpoint=v;case MODEL->model=v;case PROMPT->prompt=v;default->{}}}
 public boolean keyPressed(int k){
  if(focus==Focus.NONE)return false;
  if(k==InputConstants.KEY_ESCAPE||k==InputConstants.KEY_RETURN){if(focus==Focus.PROMPT&&k==InputConstants.KEY_RETURN)ask();else focus=Focus.NONE;return true;}
  String v=value();if(k==InputConstants.KEY_BACKSPACE&&!v.isEmpty()){value(v.substring(0,v.length()-1));return true;}return true;
 }
 public boolean charTyped(char c){if(focus==Focus.NONE||Character.isISOControl(c))return false;String v=value();if(v.length()<400)value(v+c);return true;}
 private void ask(){
  if(busy||prompt.isBlank()||model.isBlank())return;
  try{LocalAiAssistantClient.normalizeEndpoint(endpoint);}catch(Exception e){status=e.getMessage();return;}
  save();String q=prompt;prompt="";busy=true;scroll=0;history.add(new LocalAiAssistantClient.Turn("user",q));trimHistory();addMessage("Ты: "+q);
  LocalAiAssistantClient.ask(endpoint,model,history,(answer,error)->{
   busy=false;if(error!=null){status=error.getMessage();addMessage("AI: Ошибка "+status);return;}
   history.add(new LocalAiAssistantClient.Turn("assistant",answer));trimHistory();parse(answer);
  });
 }
 private void addMessage(String value){String safe=value==null?"":value;if(safe.length()>2400)safe=safe.substring(0,2397)+"...";messages.add(safe);while(messages.size()>20)messages.remove(0);}
 private void trimHistory(){while(history.size()>12)history.remove(0);}
 private void parse(String answer){
  String message=answer;
  try{String json=answer==null?"":answer.trim();if(json.startsWith("```")){int first=json.indexOf((char)10),last=json.lastIndexOf("```");if(first>=0&&last>first)json=json.substring(first+1,last).trim();}JsonObject j=JsonParser.parseString(json).getAsJsonObject();if(j.has("message"))message=j.get("message").getAsString();if("theme".equals(j.has("kind")?j.get("kind").getAsString():"")&&j.has("theme"))theme=j.getAsJsonObject("theme").deepCopy();}catch(Exception ignored){}
  addMessage("AI: "+message);status=theme==null?"Ответ получен.":"Подготовлен стиль — нажми «Применить тему».";
 }
 private void applyTheme(){
  CustomTheme t=ModuleManager.getInstance().get(CustomTheme.class);if(t==null||theme==null)return;
  ConfigSystem.getInstance().initialize();
  slider("glass_iridescence",t.glassIridescence);slider("liquid_metal",t.liquidMetal);slider("glass_transparency",t.glassTransparency);
  slider("glass_depth",t.glassDepth);slider("click_gui_radius",t.clickGuiRadius);slider("container_opacity",t.containerOpacity);
  bool("glass_screens",t.glassScreens);bool("glass_tooltips",t.glassTooltips);bool("container_slot_frames",t.containerSlotFrames);
  bool("container_glass_background",t.containerGlassBackground);MenuScreen.syncTheme();
  status=ConfigSystem.getInstance().saveCurrent()?"Стиль применён и сохранён.":"Стиль применён, ошибка сохранения.";theme=null;
 }
 private void slider(String k,SliderSetting s){if(theme.has(k)&&theme.get(k).isJsonPrimitive()&&theme.getAsJsonPrimitive(k).isNumber()){double v=theme.get(k).getAsDouble();if(Double.isFinite(v))s.set(v);}}
 private void bool(String k,BooleanSetting s){if(theme.has(k)&&theme.get(k).isJsonPrimitive()&&theme.getAsJsonPrimitive(k).isBoolean())s.set(theme.get(k).getAsBoolean());}
 private Path path(){return net.minecraft.client.Minecraft.getInstance().gameDirectory.toPath().resolve("enoughvisuals").resolve("ai-assistant.json");}
 private void load(){if(loaded)return;loaded=true;try{Path p=path();if(!Files.exists(p))return;JsonObject j=JsonParser.parseString(Files.readString(p,StandardCharsets.UTF_8)).getAsJsonObject();endpoint=j.has("endpoint")?j.get("endpoint").getAsString():endpoint;model=j.has("model")?j.get("model").getAsString():model;}catch(Exception e){status="Ошибка чтения настроек.";}}
 private void save(){try{Path p=path();Files.createDirectories(p.getParent());JsonObject j=new JsonObject();j.addProperty("endpoint",endpoint);j.addProperty("model",model);Files.writeString(p,j.toString(),StandardCharsets.UTF_8);}catch(Exception e){status="Ошибка сохранения настроек.";}}
}
