import { http } from './http'
export const fetchUsers = async () => (await http.get('/admin/users')).data
export const fetchRoles = async () => (await http.get('/admin/roles')).data
export const fetchTenants = async () => (await http.get('/admin/tenants')).data
export const createUser = async (input) => (await http.post('/admin/users', input)).data
export const fetchUserManagementStatus = async () => (await http.get('/admin/user-management/status')).data
