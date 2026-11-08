<script setup>
import { onMounted, reactive, ref } from 'vue'
import { fetchUsers, fetchRoles, fetchTenants, createUser, fetchUserManagementStatus } from '@/services/users'
const users = ref([]), roles = ref([]), tenants = ref([])
const ready = ref(false)
const loading = ref(true), saving = ref(false), error = ref(''), success = ref('')
const form = reactive({ name: '', email: '', initialPassword: '', roleCodes: ['ANALYST'], tenantCodes: ['tenant-a'], allowSystemB: true })
async function load() {
 loading.value=true; error.value=''
 try {
  const [u,r,t,status]=await Promise.all([fetchUsers(),fetchRoles(),fetchTenants(),fetchUserManagementStatus()])
  users.value=u;roles.value=r;tenants.value=t;ready.value=status.configured
 }
 catch(err) { error.value=err.response?.data?.message || '加载失败，请确认系统 A 后端已启动。' }
 finally { loading.value=false }
}
async function submit() {
 saving.value=true; error.value=''; success.value=''
 try {
  const created=await createUser({ ...form,email:form.email.trim(),name:form.name.trim() })
  form.initialPassword='';form.name='';form.email=''
  success.value=`已创建 ${created.email}，可以使用刚设置的密码在统一认证中心登录。`
  users.value=await fetchUsers()
 } catch(err) { error.value=err.response?.data?.message || '创建失败，请检查网络后重试。' }
 finally { saving.value=false }
}
onMounted(load)
</script>
<template>
<section class="users-page">
 <header><p class="eyebrow">系统 A / 账号与访问</p><h2>用户管理</h2><p>新增统一登录账号，并分配业务系统的角色与租户。</p></header>
 <p v-if="!loading && !ready" role="status" class="notice pending">新增账号暂不可用：请联系管理员启用统一账号管理。现有用户仍可正常登录。</p>
 <p v-if="error" role="alert" class="notice error">{{ error }}</p><p v-if="success" role="status" class="notice success">{{ success }}</p>
 <div class="users-layout">
  <form class="card create-form" @submit.prevent="submit"><h3>新增登录用户</h3>
   <div class="field"><label for="newName">姓名</label><input id="newName" v-model="form.name" required maxlength="100" autocomplete="off" placeholder="例如：张三" /></div>
   <div class="field"><label for="newEmail">登录邮箱</label><input id="newEmail" v-model="form.email" required type="email" maxlength="254" autocomplete="off" placeholder="name@example.com" /></div>
   <div class="field"><label for="newPassword">初始密码</label><input id="newPassword" v-model="form.initialPassword" required type="password" minlength="12" maxlength="128" autocomplete="new-password" placeholder="至少 12 个字符" /></div>
   <fieldset><legend>系统 A 角色（至少选择一项）</legend><label v-for="role in roles" :key="role.id" class="choice"><input v-model="form.roleCodes" type="checkbox" :value="role.code" />{{ role.name }} <small>{{ role.code }}</small></label></fieldset>
   <fieldset><legend>可访问租户（至少选择一项）</legend><label v-for="tenant in tenants" :key="tenant.id" class="choice"><input v-model="form.tenantCodes" type="checkbox" :value="tenant.id" />{{ tenant.name }}</label></fieldset>
   <label class="choice"><input v-model="form.allowSystemB" type="checkbox" />同时允许登录系统 B</label>
   <p class="hint">B 首次登录时建立本地用户，授予分析师角色和所选租户。初始密码仅交给认证中心设置，不会显示在用户列表中。</p>
   <button class="btn btn-primary" :disabled="loading || saving || !ready || !form.roleCodes.length || !form.tenantCodes.length">{{ saving ? '正在创建…' : '创建用户' }}</button>
  </form>
  <section class="card user-list"><header class="list-heading"><h3>系统 A 用户 <span>{{ users.length }}</span></h3><button class="btn btn-secondary" :disabled="loading || saving" @click="load">刷新列表</button></header>
   <p v-if="loading" role="status">正在加载用户…</p><p v-else-if="!users.length">暂无用户。</p>
   <div v-else class="table-wrap"><table><thead><tr><th>用户</th><th>角色</th><th>租户</th><th>状态</th></tr></thead><tbody><tr v-for="user in users" :key="user.id"><td><strong>{{ user.name }}</strong><small>{{ user.email }}</small></td><td>{{ user.roles.join(' / ') }}</td><td>{{ user.tenants.map(t => t.name).join('、') }}</td><td><span class="status">{{ user.enabled ? '启用' : '停用' }}</span></td></tr></tbody></table></div>
  </section>
 </div>
</section>
</template>
<style scoped>
.users-page{display:grid;gap:22px}.users-page h2{font-size:30px;margin:4px 0 10px}.users-page h3{margin:0 0 18px}.users-page header p{color:var(--color-ink-soft)}.users-layout{display:grid;grid-template-columns:minmax(300px,380px) minmax(0,1fr);gap:24px;align-items:start}.create-form,.user-list{padding:26px}.create-form{display:grid;gap:18px}.create-form h3{margin:0}.choice{display:flex;gap:9px;align-items:center;font-size:14px;margin:7px 0}.choice input{accent-color:#0f766e}.choice small{color:#69758a}fieldset{border:1px solid var(--color-border);border-radius:10px;padding:12px}legend{font-size:13px;color:var(--color-ink-soft)}.hint{font-size:12px;line-height:1.7;color:var(--color-ink-soft);margin:0}.list-heading{display:flex;justify-content:space-between;align-items:center;gap:12px;margin-bottom:18px}.list-heading h3{margin:0}.list-heading span{color:#0f766e}.table-wrap{overflow:auto}table{width:100%;border-collapse:collapse;font-size:13px}th,td{text-align:left;padding:16px 10px;border-bottom:1px solid var(--color-border)}th{color:var(--color-ink-soft)}td small{display:block;color:var(--color-ink-soft);margin-top:5px}.status{color:#08795e;background:#e3f7ef;padding:5px 8px;border-radius:20px}.notice{padding:16px;border-radius:10px;margin:0}.pending{background:#fff6dd;color:#79570b}.error{background:#fff0ed;color:#a72c20}.success{background:#e3f7ef;color:#08614b}button:disabled{opacity:.5;cursor:default}@media(max-width:1100px){.users-layout{grid-template-columns:1fr}}
</style>
