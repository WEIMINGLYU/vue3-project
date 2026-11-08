package com.tenantflow.service;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
@Service
@ConditionalOnProperty(name="tenantflow.users.enabled",havingValue="true")
public class KeycloakUserAdmin {
 private final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
 private final ObjectMapper json;
 private final String issuer,client,secret,adminUrl;
 public KeycloakUserAdmin(ObjectMapper json,@Value("${tenantflow.sso.issuer}") String issuer,
  @Value("${tenantflow.users.client-id:tenantflow-user-manager}") String client,
  @Value("${tenantflow.users.client-secret:}") String secret) {
  this.json=json;this.issuer=issuer;this.client=client;this.secret=secret;
  adminUrl=issuer.replace("/realms/","/admin/realms/");
 }
 private ResponseStatusException unavailable() {return new ResponseStatusException(HttpStatus.BAD_GATEWAY,"认证中心用户服务不可用，请检查服务账号配置。");}
 public boolean configured() {return !secret.isBlank();}
 private String token() {
  if(secret.isBlank()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"用户管理尚未连接认证中心，请配置后台服务账号。");
  String body="grant_type=client_credentials&client_id="+encode(client)+"&client_secret="+encode(secret);
  try {
   var r=http.send(HttpRequest.newBuilder(URI.create(issuer+"/protocol/openid-connect/token"))
    .timeout(Duration.ofSeconds(10)).header("Content-Type","application/x-www-form-urlencoded")
    .POST(HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString());
   if(r.statusCode()!=200) throw unavailable();
   return json.readTree(r.body()).get("access_token").asText();
  } catch(InterruptedException ex) {Thread.currentThread().interrupt();throw unavailable();}
  catch(java.io.IOException ex) {throw unavailable();}
 }
 private String encode(String v) {return java.net.URLEncoder.encode(v,java.nio.charset.StandardCharsets.UTF_8);}
 private HttpResponse<String> send(String method,String path,Object body) {
  try {
   var req=HttpRequest.newBuilder(URI.create(adminUrl+path)).timeout(Duration.ofSeconds(10))
    .header("Authorization","Bearer "+token()).header("Content-Type","application/json");
   req.method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
   return http.send(req.build(),HttpResponse.BodyHandlers.ofString());
  } catch(InterruptedException ex) {Thread.currentThread().interrupt();throw unavailable();}
  catch(java.io.IOException ex) {throw unavailable();}
 }
 public String create(String email,String name,String password,List<String> bTenants) {
  var r=send("POST","/users",Map.of("username",email,"email",email,"emailVerified",true,"firstName",name,"enabled",false,
   "attributes",Map.of("tenantflow_b_tenants",bTenants),"credentials",List.of(Map.of("type","password","value",password,"temporary",false))));
  if(r.statusCode()==409) throw new ResponseStatusException(HttpStatus.CONFLICT,"该登录邮箱已存在，请使用其他邮箱。");
  if(r.statusCode()==400) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"认证中心拒绝此用户资料或密码，请检查填写内容和密码策略。");
  if(r.statusCode()!=201) throw unavailable();
  String location=r.headers().firstValue("Location").orElseThrow(this::unavailable);
  String id=location.substring(location.lastIndexOf('/')+1);
  try {UUID.fromString(id);} catch(IllegalArgumentException ex) {throw unavailable();}
  return id;
 }
 public void enable(String id) {if(send("PUT","/users/"+id,Map.of("enabled",true)).statusCode()!=204) throw unavailable();}
 public void remove(String id) {int status=send("DELETE","/users/"+id,null).statusCode();if(status!=204&&status!=404) throw unavailable();}
}
