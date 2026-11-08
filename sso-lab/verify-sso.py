"""Integration check against a running local lab. Uses only Python standard library.
Never prints or persists tokens/cookies. This login belongs to the seeded learning account.
"""
import base64, hashlib, html, http.cookiejar, json, secrets, unittest
from html.parser import HTMLParser
from urllib.parse import urlencode, urlparse, parse_qs, urljoin
from urllib.request import build_opener, HTTPCookieProcessor, HTTPRedirectHandler, Request
from urllib.error import HTTPError

ISSUER = 'http://127.0.0.1:9090/realms/sso-learning'
class StopAtApp(HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        if urlparse(newurl).port in (5173,5174): return None
        return super().redirect_request(req, fp, code, msg, headers, newurl)
class Form(HTMLParser):
    action = None
    def handle_starttag(self, tag, attrs):
        d = dict(attrs)
        if tag == 'form' and d.get('id') == 'kc-form-login': self.action = d.get('action')

def request(opener, url, data=None, token=None):
    headers = {'Authorization':'Bearer '+token} if token else {}
    req = Request(url, data=urlencode(data).encode() if data is not None else None, headers=headers)
    try:
        with opener.open(req,timeout=15) as r: return r.status,r.read().decode(),r.headers
    except HTTPError as e: return e.code,e.read().decode(),e.headers

def auth_start(opener, app, prompt=None):
    verifier=secrets.token_urlsafe(48)
    challenge=base64.urlsafe_b64encode(hashlib.sha256(verifier.encode()).digest()).decode().rstrip('=')
    state=secrets.token_urlsafe(24)
    redirect=f'http://127.0.0.1:{5173 if app=="a" else 5174}/'+('overview' if app=='a' else '')
    params={'client_id':'tenantflow-'+app,'redirect_uri':redirect,'response_type':'code','scope':'openid profile email','state':state,'nonce':secrets.token_urlsafe(24),'code_challenge':challenge,'code_challenge_method':'S256'}
    if prompt: params['prompt']=prompt
    return request(opener,ISSUER+'/protocol/openid-connect/auth?'+urlencode(params)),verifier,state,redirect

def exchange(opener, app, code, verifier, redirect):
    return request(opener,ISSUER+'/protocol/openid-connect/token',{'grant_type':'authorization_code','client_id':'tenantflow-'+app,'code':code,'code_verifier':verifier,'redirect_uri':redirect})

class SsoIntegration(unittest.TestCase):
    def test_real_sso_and_isolation(self):
        # Browsers treat loopback as a trustworthy context; urllib otherwise drops Secure cookies.
        # This test targets only hard-coded 127.0.0.1 lab URLs.
        browser=build_opener(HTTPCookieProcessor(http.cookiejar.CookieJar(policy=http.cookiejar.DefaultCookiePolicy(secure_protocols=('https','wss','http')))),StopAtApp())
        clean=build_opener(StopAtApp())
        (status,page,headers),verifier,state,redirect=auth_start(browser,'a')
        self.assertEqual(status,200)
        form=Form();form.feed(page);self.assertIsNotNone(form.action,'First login must show Keycloak form')
        status,body,headers=request(browser,html.unescape(form.action),{'username':'alex.chen@example.com','password':'LearnSSO-2026!','credentialId':''})
        self.assertEqual(status,302,'Login should return authorization code')
        callback=parse_qs(urlparse(headers['Location']).query)
        self.assertEqual(callback['state'][0],state)
        code=callback['code'][0]
        status,body,_=exchange(browser,'a',code,verifier,redirect);self.assertEqual(status,200)
        a=json.loads(body);token_a=a['access_token']
        self.assertNotEqual(exchange(browser,'a',code,verifier,redirect)[0],200,'Code must be single-use')
        # B must receive a fresh authorization code without showing another password form.
        (status,body,headers),verifier,state,redirect=auth_start(browser,'b')
        self.assertEqual(status,302,'SSO cookie must suppress the second login form')
        callback=parse_qs(urlparse(headers['Location']).query);self.assertEqual(callback['state'][0],state)
        status,body,_=exchange(browser,'b',callback['code'][0],verifier,redirect);self.assertEqual(status,200)
        b=json.loads(body);token_b=b['access_token'];self.assertNotEqual(token_a,token_b)
        for port,token,other in [(8080,token_a,token_b),(8081,token_b,token_a)]:
            base=f'http://127.0.0.1:{port}/api'
            status,body,_=request(clean,base+'/auth/me',token=token);self.assertEqual(status,200)
            self.assertEqual(json.loads(body)['email'],'alex.chen@example.com')
            status,body,_=request(clean,base+'/reports/orders?tenantId=tenant-a',token=token);self.assertEqual(status,200)
            self.assertGreater(json.loads(body)['total'],0)
            self.assertEqual(request(clean,base+'/auth/me')[0],401)
            self.assertEqual(request(clean,base+'/auth/me',token=other)[0],401,'Cross-system token must be rejected')
            parts=token.split('.');payload=json.loads(base64.urlsafe_b64decode(parts[1]+'=='));payload['email']='attacker@example.com'
            parts[1]=base64.urlsafe_b64encode(json.dumps(payload).encode()).decode().rstrip('=')
            self.assertEqual(request(clean,base+'/auth/me',token='.'.join(parts))[0],401,'Tampered JWT must be rejected')
            self.assertEqual(request(clean,base+'/auth/sso/exchange',{'code':'fake'})[0],401,'Legacy demo login must not bypass OIDC')
        # A fresh browser has no SSO cookie.
        (status,body,headers),_,_,_=auth_start(clean,'b','none')
        self.assertEqual(status,302)
        self.assertEqual(parse_qs(urlparse(headers['Location']).query)['error'][0],'login_required')
        # Wrong PKCE verifier must not redeem a valid code.
        (status,body,headers),v,_,redirect=auth_start(browser,'b')
        code=parse_qs(urlparse(headers['Location']).query)['code'][0]
        self.assertEqual(exchange(browser,'b',code,'wrong-verifier',redirect)[0],400)
        # End SSO session via the standard end-session endpoint.
        status,_,_=request(browser,ISSUER+'/protocol/openid-connect/logout?'+urlencode({'id_token_hint':b['id_token'],'post_logout_redirect_uri':'http://127.0.0.1:5174/'}))
        self.assertEqual(status,302)
        (status,body,headers),_,_,_=auth_start(browser,'b','none')
        self.assertEqual(parse_qs(urlparse(headers['Location']).query)['error'][0],'login_required')
        print('Verified: first login, cross-app SSO, separate tokens, JWT signature, audience/client isolation, single-use code, PKCE, clean browser, logout.')
if __name__=='__main__': unittest.main()
