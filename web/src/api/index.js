import axios from 'axios'

const api = axios.create({
  baseURL: 'http://localhost:8080/api',
  timeout: 10000,
  headers: { 'Content-Type': 'application/json' }
})

// 后端错误统一返回 HTTP 200 + {ok:false,msg}，这里拦截，避免前端把失败当成功
api.interceptors.response.use(
  res => {
    const body = res.data
    if (body && typeof body === 'object' && body.ok === false) {
      const err = new Error(body.msg || '操作失败')
      err.response = { data: body }
      return Promise.reject(err)
    }
    return res
  },
  err => Promise.reject(err)
)

export default {
  // 商品
  getBooks(keyword = '', categoryId = null, order = 'asc') {
    const params = { order }
    if (keyword) params.keyword = keyword
    if (categoryId) params.categoryId = categoryId
    return api.get('/books', { params })
  },
  getBooksSorted(order = 'asc') {
    return api.get('/books/sorted', { params: { order } })
  },
  publish(data) {
    return api.post('/books', data)
  },
  myBooks(sellerId) {
    return api.get('/books/mine', { params: { sellerId } })
  },
  updateBook(data) {
    return api.post('/books/update', data)
  },
  deleteBook(sellerId, productId) {
    return api.post('/books/delete', { sellerId, productId })
  },
  changeBookStatus(sellerId, productId, status) {
    return api.post('/books/status', { sellerId, productId, status })
  },
  buyTop(sellerId, productId) {
    return api.post('/books/top', { sellerId, productId })
  },
  topRule() {
    return api.get('/books/topRule')
  },
  // 用户
  register(username, password) {
    return api.post('/register', { username, password })
  },
  login(username, password) {
    return api.post('/login', { username, password })
  },
  getUser(id) {
    return api.get('/user', { params: { id } })
  },
  changePassword(userId, oldPwd, newPwd) {
    return api.post('/password', { userId, oldPwd, newPwd })
  },
  recharge(userId, amount) {
    return api.post('/recharge', { userId, amount })
  },
  wallet(userId) {
    return api.get('/wallet', { params: { userId } })
  },
  accounts() {
    return api.get('/accounts')
  },
  // 订单
  placeOrder(buyerId, items) {
    const list = items.map(i => ({ productId: i.productId, quantity: i.quantity }))
    return api.post('/orders', { buyerId, items: list })
  },
  myOrders(buyerId) {
    return api.get('/orders/mine', { params: { buyerId } })
  },
  soldOrders(sellerId) {
    return api.get('/orders/sold', { params: { sellerId } })
  },
  confirm(sellerId, orderNo) {
    return api.post('/orders/confirm', { sellerId, orderNo })
  },
  cancel(buyerId, orderNo) {
    return api.post('/orders/cancel', { buyerId, orderNo })
  },
  // 统计
  getStats() {
    return api.get('/stats')
  },
  // 管理员
  adminUsers(adminId) {
    return api.get('/admin/users', { params: { adminId } })
  },
  adminProducts(adminId) {
    return api.get('/books')
  },
  adminOffShelf(adminId, productId) {
    return api.post('/admin/offShelf', { adminId, productId })
  },
  freezeUser(adminId, userId, status) {
    return api.post('/admin/freeze', { adminId, userId, status })
  }
}
