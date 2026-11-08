"""Run only after the user approves the Keycloak administrative bootstrap step.
Creates a realm-scoped user-management client, then removes temporary bootstrap access.
No secret or token is printed. Runtime configuration is excluded from Git.
"""
import json,secrets,sys
from pathlib import Path
from urllib.request import Request,urlopen
from urllib.parse import urlencode
from urllib.error import HTTPError
ROOT=Path(__file__).resolve().parent
BASE='http://127.0.0.1:9090'
REALM='sso-learning'

def request(method,path,body=None,token=None,form=False):
    headers={}
    if token: headers['Authorization']='Bearer '+token
    if body is not None:
        headers['Content-Type']='application/x-www-form-urlencoded' if form else 'application/json'
        body=(urlencode(body) if form else json.dumps(body)).encode()
    try:
        with urlopen(Request(BASE+path,data=body,headers=headers,method=method),timeout=15) as response:
            data=response.read()
            return json.loads(data) if data else None
    except HTTPError as error:
        raise RuntimeError(f'Keycloak setup failed: HTTP {error.code}, {method} {path.split("?")[0]}') from None

def main():
    bootstrap=json.loads((ROOT/'runtime/bootstrap-manager.json').read_text(encoding='utf-8-sig'))
    auth=request('POST','/realms/master/protocol/openid-connect/token',{'grant_type':'client_credentials','client_id':bootstrap['clientId'],'client_secret':bootstrap['secret']},form=True)['access_token']
    def api(method,path,body=None): return request(method,'/admin/realms/'+REALM+path,body,auth)
    secret=secrets.token_hex(32)
    client_id='tenantflow-user-manager'
    existing=api('GET','/clients?'+urlencode({'clientId':client_id}))
    spec={'clientId':client_id,'name':'System A user management (backend only)','enabled':True,'publicClient':False,'serviceAccountsEnabled':True,'standardFlowEnabled':False,'directAccessGrantsEnabled':False,'fullScopeAllowed':False,'secret':secret,'protocol':'openid-connect'}
    if existing: api('PUT','/clients/'+existing[0]['id'],{**existing[0],**spec})
    else: api('POST','/clients',spec)
    manager=api('GET','/clients?'+urlencode({'clientId':client_id}))[0]
    account=api('GET','/clients/'+manager['id']+'/service-account-user')
    realm_management=api('GET','/clients?clientId=realm-management')[0]['id']
    selected=[api('GET','/clients/'+realm_management+'/roles/'+name) for name in ['manage-users','view-users','query-users']]
    api('POST','/users/'+account['id']+'/role-mappings/clients/'+realm_management,selected)
    api('POST','/clients/'+manager['id']+'/scope-mappings/clients/'+realm_management,selected)
    # Custom access attributes may be edited only by administrators, never by the account itself.
    profile=api('GET','/users/profile')
    attrs=[a for a in profile.get('attributes',[]) if a['name']!='tenantflow_b_tenants']
    for attribute in attrs:
        if attribute['name']=='lastName': attribute.pop('required',None)
    attrs.append({'name':'tenantflow_b_tenants','displayName':'System B allowed tenants','multivalued':True,'permissions':{'view':['admin'],'edit':['admin']}})
    profile['attributes']=attrs;api('PUT','/users/profile',profile)
    seed=json.loads((ROOT/'realm-import.json').read_text(encoding='utf-8'))
    for wanted in seed['clients']:
        current=api('GET','/clients?'+urlencode({'clientId':wanted['clientId']}))[0]
        current['defaultClientScopes']=list(dict.fromkeys(current.get('defaultClientScopes',[])+['basic']))
        api('PUT','/clients/'+current['id'],current)
        if wanted['clientId']=='tenantflow-b':
            mapper=next(m for m in wanted['protocolMappers'] if m['name']=='tenantflow-b-access')
            current_mappers=api('GET','/clients/'+current['id']+'/protocol-mappers/models')
            existing_mapper=next((m for m in current_mappers if m['name']==mapper['name']),None)
            if existing_mapper: api('PUT','/clients/'+current['id']+'/protocol-mappers/models/'+existing_mapper['id'],{**mapper,'id':existing_mapper['id']})
            else: api('POST','/clients/'+current['id']+'/protocol-mappers/models',mapper)
    api('PUT','',{'loginTheme':'tenantflow'})
    (ROOT/'runtime/user-management.properties').write_text('tenantflow.users.client-id='+client_id+'\ntenantflow.users.client-secret='+secret+'\n',encoding='ascii')
    # Remove the temporary master-realm client: persistent access remains restricted to this realm's users.
    temp=request('GET','/admin/realms/master/clients?'+urlencode({'clientId':bootstrap['clientId']}),token=auth)
    if temp: request('DELETE','/admin/realms/master/clients/'+temp[0]['id'],token=auth)
    (ROOT/'runtime/bootstrap-manager.json').unlink(missing_ok=True)
    print('Configured realm-scoped user management, protected B-access attribute, standard claims and theme. Temporary bootstrap access removed. Restart backends and log in again.')

if __name__=='__main__':
    try: main()
    except Exception as error:
        print(str(error),file=sys.stderr);sys.exit(1)
