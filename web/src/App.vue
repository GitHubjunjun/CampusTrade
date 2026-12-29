<template>
  <el-container style="min-height:100vh">
    <el-header class="header">
      <div class="logo">校园二手交易平台</div>
      <div class="user-area">
        <template v-if="store.isLogin">
          <el-tag type="warning" effect="dark" style="cursor:pointer" @click="openWallet">余额 ¥{{ store.user.balance }}</el-tag>
          <el-popover placement="bottom-end" :width="220" trigger="click">
            <template #reference>
              <span class="avatar-btn"><svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor"><path d="M12 12c2.7 0 4.8-2.1 4.8-4.8S14.7 2.4 12 2.4 7.2 4.5 7.2 7.2 9.3 12 12 12zm0 2.4c-3.2 0-9.6 1.6-9.6 4.8v2.4h19.2v-2.4c0-3.2-6.4-4.8-9.6-4.8z"/></svg></span>
            </template>
            <div class="user-panel">
              <div class="panel-name">{{ store.user.username }}</div>
              <div class="panel-role">{{ store.user.role === 'ADMIN' ? '管理员' : '用户' }}</div>
              <div class="panel-actions">
                <el-button size="small" type="success" @click="openRecharge">充值</el-button>
                <el-button size="small" @click="openSwitch">切换账号</el-button>
                <el-button size="small" @click="openPwd">修改密码</el-button>
                <el-button size="small" @click="logout">退出登录</el-button>
              </div>
            </div>
          </el-popover>
        </template>
        <template v-else>
          <el-popover placement="bottom-end" :width="300" trigger="click" v-model:visible="loginPopover">
            <template #reference>
              <span class="avatar-btn"><svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor"><path d="M12 12c2.7 0 4.8-2.1 4.8-4.8S14.7 2.4 12 2.4 7.2 4.5 7.2 7.2 9.3 12 12 12zm0 2.4c-3.2 0-9.6 1.6-9.6 4.8v2.4h19.2v-2.4c0-3.2-6.4-4.8-9.6-4.8z"/></svg></span>
            </template>
            <div class="auth-panel">
              <template v-if="authMode === 'login'">
                <div class="auth-title">登录</div>
                <div class="auth-sub">已有帐户请登录</div>
                <el-input v-model="authForm.username" placeholder="用户名" size="small" />
                <el-input v-model="authForm.password" type="password" placeholder="密码" size="small"
                          show-password style="margin-top:10px" @keyup.enter="doLogin" />
                <el-button type="primary" size="small" style="width:100%;margin-top:12px" @click="doLogin">登录</el-button>
                <div class="admin-hint">
                  <div>管理员账号：admin　密码：123456</div>
                  <div style="margin-top:4px">预设卖家账号：seller　密码：123456</div>
                </div>
                <div class="auth-foot">
                  <span>我没有注册过任何账户</span>
                  <el-button link type="primary" style="font-size:12px" @click="switchAuth('register')">创建账户</el-button>
                </div>
              </template>
              <template v-else>
                <div class="auth-title">创建账户</div>
                <div class="auth-sub">用户名 2~20 位，密码 6~20 位</div>
                <el-input v-model="authForm.username" placeholder="用户名" size="small" maxlength="20" />
                <el-input v-model="authForm.password" type="password" placeholder="密码" size="small"
                          show-password maxlength="20" style="margin-top:10px" />
                <el-button type="primary" size="small" style="width:100%;margin-top:12px" @click="doRegister">注册</el-button>
                <div class="auth-foot">
                  <span>已有帐户？</span>
                  <el-button link type="primary" style="font-size:12px" @click="switchAuth('login')">去登录</el-button>
                </div>
              </template>
            </div>
          </el-popover>
        </template>
      </div>
    </el-header>

    <el-main>
      <el-tabs v-model="activeTab" type="border-card">
        <el-tab-pane label="商品浏览" name="books">
          <el-row :gutter="12" style="margin-bottom:12px">
            <el-col :span="6"><el-input v-model="keyword" placeholder="搜索商品" clearable @keyup.enter="loadBooks" /></el-col>
            <el-col :span="4">
              <el-select v-model="categoryId" placeholder="全部分类" clearable style="width:100%" @change="loadBooks">
                <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
              </el-select>
            </el-col>
            <el-col :span="4">
              <el-select v-model="sortOrder" style="width:100%" @change="loadBooks">
                <el-option label="默认排序" value="default" />
                <el-option label="价格升序" value="asc" />
                <el-option label="价格降序" value="desc" />
              </el-select>
            </el-col>
            <el-col :span="4"><el-button type="primary" @click="loadBooks">搜索</el-button></el-col>
          </el-row>
          <el-table empty-text="暂无数据" :data="books" v-loading="loading" stripe border :row-class-name="bookRowClass">
            <el-table-column prop="productId" label="ID" width="70" />
            <el-table-column prop="title" label="商品名称">
              <template #default="{ row }">
                <span v-if="row.topped" class="top-badge">置顶</span>{{ row.title }}
              </template>
            </el-table-column>
            <el-table-column prop="description" label="描述" />
            <el-table-column label="价格" width="170">
              <template #default="{ row }">
                <span v-if="row.originalPrice && Number(row.originalPrice) > 0" class="orig-price">¥{{ row.originalPrice }}</span>
                <span class="price">¥{{ row.price }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="stock" label="库存" width="70" />
            <el-table-column label="操作" width="130">
              <template #default="{ row }">
                <el-button size="small" type="primary" :disabled="row.stock <= 0" @click="addToCart(row)">加入购物车</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!books.length && !loading" description="暂无商品" />
        </el-tab-pane>

        <el-tab-pane name="cart">
          <template #label>购物车 <el-badge :value="cart.length" v-if="cart.length" /></template>
          <div v-if="!store.isLogin">
            <el-alert type="warning" :closable="false">
              <template #title>请先登录 <el-button link type="primary" style="font-size:12px;margin-left:6px" @click="openLogin">立即登录</el-button></template>
            </el-alert>
          </div>
          <template v-else>
            <el-table empty-text="暂无数据" :data="cart" stripe border>
              <el-table-column prop="title" label="商品名称" />
              <el-table-column label="二手价" width="110"><template #default="{ row }">¥{{ row.price }}</template></el-table-column>
              <el-table-column label="数量" width="160">
                <template #default="{ row }"><el-input-number v-model="row.quantity" :min="1" :max="100" size="small" /></template>
              </el-table-column>
              <el-table-column label="小计" width="110"><template #default="{ row }">¥{{ (Number(row.price) * row.quantity).toFixed(2) }}</template></el-table-column>
              <el-table-column width="80"><template #default="{ $index }"><el-button size="small" type="danger" @click="cart.splice($index,1)">删</el-button></template></el-table-column>
            </el-table>
            <div style="margin-top:16px;text-align:right">
              <span style="margin-right:16px">合计：<b style="color:#f56c6c">¥{{ total }}</b></span>
              <el-button type="success" :disabled="!cart.length" @click="checkout">下单</el-button>
            </div>
            <el-empty v-if="!cart.length" description="购物车为空" />
          </template>
        </el-tab-pane>

        <el-tab-pane label="我的订单" name="orders">
          <div v-if="!store.isLogin">
            <el-alert type="warning" :closable="false">
              <template #title>请先登录 <el-button link type="primary" style="font-size:12px;margin-left:6px" @click="openLogin">立即登录</el-button></template>
            </el-alert>
          </div>
          <el-table empty-text="暂无数据" v-else :data="orders" stripe border>
            <el-table-column prop="orderNo" label="订单号"><template #default="{ row }">{{ row.orderNo.substring(0,8) }}</template></el-table-column>
            <el-table-column prop="amount" label="金额" width="110"><template #default="{ row }">¥{{ row.amount }}</template></el-table-column>
            <el-table-column prop="quantity" label="数量" width="80" />
            <el-table-column label="状态" width="110"><template #default="{ row }"><el-tag :type="statusType(row.status)">{{ row.statusText || statusText(row.status) }}</el-tag></template></el-table-column>
            <el-table-column label="操作" width="100">
              <template #default="{ row }">
                <el-button size="small" v-if="row.status === 'PENDING'" @click="doCancel(row)">取消</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="卖出的订单" name="sold">
          <div v-if="!store.isLogin">
            <el-alert type="warning" :closable="false">
              <template #title>请先登录 <el-button link type="primary" style="font-size:12px;margin-left:6px" @click="openLogin">立即登录</el-button></template>
            </el-alert>
          </div>
          <el-table empty-text="暂无数据" v-else :data="soldOrders" stripe border>
            <el-table-column prop="orderNo" label="订单号"><template #default="{ row }">{{ row.orderNo.substring(0,8) }}</template></el-table-column>
            <el-table-column prop="amount" label="金额" width="100"><template #default="{ row }">¥{{ row.amount }}</template></el-table-column>
            <el-table-column label="手续费" width="90"><template #default="{ row }"><span class="fee-cost">-¥{{ row.fee }}</span></template></el-table-column>
            <el-table-column label="我的收益" width="100"><template #default="{ row }"><span class="fee-income">¥{{ row.sellerIncome }}</span></template></el-table-column>
            <el-table-column prop="quantity" label="数量" width="70" />
            <el-table-column label="状态" width="110"><template #default="{ row }"><el-tag :type="statusType(row.status)">{{ row.statusText || statusText(row.status) }}</el-tag></template></el-table-column>
            <el-table-column label="操作" width="110">
              <template #default="{ row }">
                <el-button size="small" v-if="row.status === 'PENDING'" type="success" @click="doConfirm(row)">确认订单</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="我的商品" name="mine">
          <div v-if="!store.isLogin">
            <el-alert type="warning" :closable="false">
              <template #title>请先登录 <el-button link type="primary" style="font-size:12px;margin-left:6px" @click="openLogin">立即登录</el-button></template>
            </el-alert>
          </div>
          <el-table empty-text="暂无数据" v-else :data="myProducts" stripe border>
            <el-table-column prop="productId" label="ID" width="70" />
            <el-table-column prop="title" label="商品名称">
              <template #default="{ row }"><span v-if="row.topped" class="top-badge">置顶</span>{{ row.title }}</template>
            </el-table-column>
            <el-table-column label="二手价" width="110"><template #default="{ row }">¥{{ row.price }}</template></el-table-column>
            <el-table-column prop="stock" label="库存" width="80" />
            <el-table-column label="状态" width="100"><template #default="{ row }"><el-tag :type="row.status === 'ONSALE' ? 'success' : 'info'">{{ row.statusText || productStatusText(row.status) }}</el-tag></template></el-table-column>
            <el-table-column label="操作" width="230">
              <template #default="{ row }">
                <el-button size="small" @click="openEdit(row)">修改</el-button>
                <el-button size="small" @click="toggleStatus(row)">{{ row.status === 'ONSALE' ? '下架' : '上架' }}</el-button>
                <el-button size="small" type="danger" @click="doDeleteProduct(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="发布商品" name="publish">
          <div v-if="!store.isLogin">
            <el-alert type="warning" :closable="false">
              <template #title>请先登录 <el-button link type="primary" style="font-size:12px;margin-left:6px" @click="openLogin">立即登录</el-button></template>
            </el-alert>
          </div>
          <el-form v-else :model="pubForm" label-width="90px" style="max-width:520px">
            <el-form-item label="商品名称"><el-input v-model="pubForm.title" placeholder="如：九成新无线耳机" /></el-form-item>
            <el-form-item label="分类">
              <el-select v-model="pubForm.categoryId" style="width:100%">
                <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="二手价"><el-input-number v-model="pubForm.price" :min="0.01" :precision="2" /></el-form-item>
            <el-form-item label="费用预估">
              <div class="fee-preview">
                <div>平台手续费（0.6%）：<b class="fee-cost">¥{{ pubFee }}</b></div>
                <div style="margin-top:4px">成交后你的实际收益：<b class="fee-income">¥{{ pubIncome }}</b></div>
              </div>
            </el-form-item>
            <el-form-item label="原始价"><el-input-number v-model="pubForm.originalPrice" :min="0" :precision="2" /></el-form-item>
            <el-form-item label="库存"><el-input-number v-model="pubForm.stock" :min="0" /></el-form-item>
            <el-form-item label="加曝光">
              <div style="display:flex;align-items:center;gap:8px">
                <el-switch v-model="pubForm.topped" />
                <el-tooltip placement="top">
                  <template #content>付费5元置顶：商品在默认排序中排第一并高亮显示。<br>费用不可退、不可撤销，删除商品不予退费。<br>下架/上架/修改详情仍有效。</template>
                  <el-button link type="info" circle size="small">!</el-button>
                </el-tooltip>
              </div>
            </el-form-item>
            <el-form-item label="描述"><el-input v-model="pubForm.description" type="textarea" :rows="2" /></el-form-item>
            <el-form-item><el-button type="primary" @click="doPublish">发布</el-button></el-form-item>
          </el-form>
        </el-tab-pane>

        <el-tab-pane label="统计报表" name="stats">
          <div v-if="stats">
            <div class="stat-card"><div class="label">成交总额</div><div class="value">¥{{ stats.totalSales }}</div></div>
          </div>
          <el-divider content-position="left">分类统计</el-divider>
          <el-tag v-for="(s, i) in stats?.status || []" :key="i" style="margin:4px" effect="plain">{{ s }}</el-tag>
        </el-tab-pane>

        <el-tab-pane v-if="store.isAdmin" label="⚙ 管理" name="admin">
          <el-alert type="info" :closable="false" show-icon style="margin-bottom:14px"
                    title="管理员权限：查看所有用户、冻结违规账号、下架违规商品、查看平台统计" />
          <div style="margin-bottom:14px">
            <div class="stat-card"><div class="label">平台成交总额</div><div class="value">¥{{ adminStats.totalSales }}</div></div>
            <div class="stat-card"><div class="label">注册用户数</div><div class="value">{{ adminUsers.length }}</div></div>
          </div>
          <el-divider content-position="left">用户列表</el-divider>
          <el-table empty-text="暂无数据" :data="adminUsers" stripe border size="small">
            <el-table-column prop="userId" label="ID" width="80" />
            <el-table-column prop="username" label="用户名" />
            <el-table-column label="角色" width="100">
              <template #default="{ row }">{{ row.role === 'ADMIN' ? '管理员' : '普通用户' }}</template>
            </el-table-column>
            <el-table-column prop="balance" label="余额" width="110" />
            <el-table-column label="状态" width="90">
              <template #default="{ row }"><el-tag :type="row.status === 'FROZEN' ? 'danger' : 'success'" size="small">{{ row.status === 'FROZEN' ? '已冻结' : '正常' }}</el-tag></template>
            </el-table-column>
            <el-table-column label="操作" width="110">
              <template #default="{ row }">
                <el-button size="small" v-if="row.role !== 'ADMIN'" :type="row.status === 'FROZEN' ? 'success' : 'danger'" @click="doFreeze(row)">{{ row.status === 'FROZEN' ? '解冻' : '冻结' }}</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-divider content-position="left">违规商品下架</el-divider>
          <el-table empty-text="暂无数据" :data="adminProducts" stripe border size="small">
            <el-table-column prop="productId" label="ID" width="80" />
            <el-table-column prop="title" label="商品" />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">{{ row.statusText || productStatusText(row.status) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="110">
              <template #default="{ row }">
                <el-button size="small" v-if="row.status === 'ONSALE'" type="warning" @click="doOffShelf(row)">下架</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-main>

    <el-dialog v-model="walletVisible" title="余额明细" width="560px">
      <div style="margin-bottom:14px;padding:14px;background:#f8fafc;border-radius:8px;display:flex;align-items:center;justify-content:space-between">
        <div>
          <div style="font-size:13px;color:#64748b">当前余额</div>
          <div style="font-size:26px;font-weight:700;color:#2563eb">¥{{ store.user.balance }}</div>
        </div>
        <el-button type="primary" @click="walletVisible = false; openRecharge()">充值</el-button>
      </div>
      <el-table :data="walletLogs" stripe border size="small" empty-text="暂无流水">
        <el-table-column label="类型" width="100">
          <template #default="{ row }">
            <el-tag :type="Number(row.amount) > 0 ? 'success' : 'danger'" size="small">{{ walletType(row.type) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="说明" />
        <el-table-column label="金额" width="110">
          <template #default="{ row }">
            <b :style="{ color: Number(row.amount) > 0 ? '#16a34a' : '#e11d48' }">{{ Number(row.amount) > 0 ? '+' : '' }}¥{{ row.amount }}</b>
          </template>
        </el-table-column>
        <el-table-column prop="time" label="时间" width="150" />
      </el-table>
    </el-dialog>

    <el-dialog v-model="switchVisible" title="切换账号" width="420px">
      <div style="color:#64748b;font-size:13px;margin-bottom:12px">点击「切换」即可快速切换，无需输入密码</div>
      <el-table :data="testAccounts" stripe border size="small">
        <el-table-column prop="username" label="用户名" />
        <el-table-column prop="desc" label="说明">
          <template #default="{ row }"><div style="white-space:pre-line;line-height:1.5;font-size:12px">{{ row.desc }}</div></template>
        </el-table-column>
        <el-table-column label="操作" width="90">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="switchTo(row.username)">切换</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>

    <el-dialog v-model="rechargeVisible" title="账户充值" width="400px">
      <div style="margin-bottom:12px;color:#64748b;font-size:13px">当前余额：¥{{ store.user.balance }}</div>
      <el-input-number v-model="rechargeAmount" :min="1" :precision="2" style="width:100%" />
      <div style="margin-top:10px">
        <el-button size="small" v-for="v in [100,500,1000]" :key="v" @click="rechargeAmount = v">+{{ v }}</el-button>
      </div>
      <template #footer>
        <el-button @click="rechargeVisible = false">取消</el-button>
        <el-button type="primary" @click="doRecharge">确认充值</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="pwdVisible" title="修改密码" width="400px">
      <el-form :model="pwdForm" label-width="80px">
        <el-form-item label="原密码"><el-input v-model="pwdForm.oldPwd" type="password" show-password /></el-form-item>
        <el-form-item label="新密码"><el-input v-model="pwdForm.newPwd" type="password" show-password placeholder="6~20 位" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pwdVisible = false">取消</el-button>
        <el-button type="primary" @click="doChangePwd">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="editVisible" title="修改商品" width="460px">
      <el-form :model="editForm" label-width="80px">
        <el-form-item label="商品名称"><el-input v-model="editForm.title" /></el-form-item>
        <el-form-item label="二手价"><el-input-number v-model="editForm.price" :min="0.01" :precision="2" /></el-form-item>
        <el-form-item label="库存"><el-input-number v-model="editForm.stock" :min="0" /></el-form-item>
        <el-form-item label="加曝光">
          <div style="display:flex;align-items:center;gap:8px">
            <el-switch :model-value="editForm.topped" :disabled="!editForm.topped && editForm.status !== 'ONSALE'" @change="doTopFromEdit" />
            <el-tooltip placement="top">
              <template #content>付费5元置顶：商品在默认排序中排第一并高亮显示。<br>费用不可退、不可撤销，删除商品不予退费。<br>下架/上架/修改详情仍有效。</template>
              <el-button link type="info" circle size="small">!</el-button>
            </el-tooltip>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" @click="doUpdateProduct">保存</el-button>
      </template>
    </el-dialog>
  </el-container>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from './api'
import { useUserStore, rememberPassword, getPassword } from './stores/user'

const store = useUserStore()
const activeTab = ref('books')
const books = ref([])
const orders = ref([])
const soldOrders = ref([])
const myProducts = ref([])
const editVisible = ref(false)
const editForm = ref({ productId: 0, title: '', price: 1, stock: 1 })
const pwdVisible = ref(false)
const pwdForm = ref({ oldPwd: '', newPwd: '' })
const rechargeVisible = ref(false)
const rechargeAmount = ref(100)
const walletVisible = ref(false)
const walletLogs = ref([])
const switchVisible = ref(false)
const testAccounts = ref([])
const adminUsers = ref([])
const adminProducts = ref([])
const adminStats = ref({ totalSales: '0.00' })
const cart = ref([])
const stats = ref(null)
const keyword = ref('')
const categoryId = ref(null)
const sortOrder = ref('default')
const loading = ref(false)
const loginPopover = ref(false)
const authMode = ref('login')
const authForm = ref({ username: '', password: '' })
const pubForm = ref({ title: '', categoryId: 1, price: 1, originalPrice: 0, stock: 1, topped: false, description: '' })
const categories = ref([{ id:1,name:'数码电子' },{ id:2,name:'教材图书' },{ id:3,name:'生活用品' },{ id:4,name:'服饰鞋包' },{ id:5,name:'运动户外' }])

const total = computed(() => cart.value.reduce((s, i) => s + Number(i.price) * i.quantity, 0).toFixed(2))
// 手续费 0.6%，不足一分免掉（向下取整到分）
const pubFee = computed(() => (Math.floor(Number(pubForm.value.price || 0) * 0.006 * 100) / 100).toFixed(2))
const pubIncome = computed(() => (Number(pubForm.value.price || 0) - Number(pubFee.value)).toFixed(2))

function switchAuth(mode) { authMode.value = mode; authForm.value = { username:'', password:'' } }
function openLogin() { authMode.value = 'login'; loginPopover.value = true }
function statusType(s) { return { PENDING:'warning', DONE:'success', CANCELLED:'info' }[s] || 'info' }
function statusText(s) { return { PENDING:'待卖家确认', DONE:'已完成', CANCELLED:'已取消' }[s] || s }
function productStatusText(s) { return { ONSALE:'在售', RESERVED:'已预订', SOLD:'已售出', OFFSHELF:'已下架' }[s] || s }

async function loadBooks() {
  loading.value = true
  try {
    const res = await api.getBooks(keyword.value, categoryId.value, sortOrder.value)
    books.value = res.data.data || []
  } catch (e) { ElMessage.error('加载商品失败：' + e.message) }
  finally { loading.value = false }
}
async function loadOrders() {
  if (!store.isLogin) return
  try { orders.value = (await api.myOrders(store.userId)).data.data || [] }
  catch (e) { ElMessage.error(e.message) }
}
async function loadSoldOrders() {
  if (!store.isLogin) return
  try { soldOrders.value = (await api.soldOrders(store.userId)).data.data || [] }
  catch (e) { ElMessage.error(e.message) }
}
async function loadStats() {
  try { stats.value = (await api.getStats()).data.data } catch (e) { ElMessage.error(e.message) }
}
watch(activeTab, t => {
  if (t === 'orders') loadOrders()
  if (t === 'sold') loadSoldOrders()
  if (t === 'mine') loadMyProducts()
  if (t === 'stats') loadStats()
  if (t === 'admin') loadAdmin()
})

function addToCart(book) {
  if (!store.isLogin) {
    ElMessageBox.confirm('请先登录，再加入购物车', '需要登录', {
      distinguishCancelAndClose:true, confirmButtonText:'去登录', cancelButtonText:'关闭', type:'warning'
    }).then(() => openLogin()).catch(() => {})
    return
  }
  const exist = cart.value.find(i => i.productId === book.productId)
  if (exist) exist.quantity++
  else cart.value.push({ productId:book.productId, title:book.title, price:book.price, quantity:1 })
  ElMessage.success('已加入购物车')
}
async function checkout() {
  try {
    const res = await api.placeOrder(store.userId, cart.value)
    ElMessage.success('下单成功 ' + (res.data.data?.length || 0) + ' 笔')
    cart.value = []; loadOrders(); refreshUser()
  } catch (e) { ElMessage.error(e.response?.data?.msg || e.message) }
}
async function doConfirm(row) {
  try {
    const res = await api.confirm(store.userId, row.orderNo)
    ElMessage.success(res.data.msg || '确认成功'); loadSoldOrders(); loadOrders(); refreshUser()
  } catch (e) { ElMessage.error(e.response?.data?.msg || e.message) }
}
async function doCancel(row) {
  try { await api.cancel(store.userId, row.orderNo); ElMessage.success('取消成功'); loadOrders(); refreshUser() }
  catch (e) { ElMessage.error(e.response?.data?.msg || e.message) }
}
async function doPublish() {
  try {
    await api.publish({ sellerId: store.userId, ...pubForm.value })
    ElMessage.success('发布成功')
    pubForm.value = { title:'', categoryId:1, price:1, originalPrice:0, stock:1, topped:false, description:'' }
    loadBooks()
  } catch (e) { ElMessage.error(e.response?.data?.msg || e.message) }
}
async function loadMyProducts() {
  if (!store.isLogin) return
  try { myProducts.value = (await api.myBooks(store.userId)).data.data || [] }
  catch (e) { ElMessage.error(e.message) }
}
function openEdit(row) {
  editForm.value = { productId: row.productId, title: row.title, price: Number(row.price),
                     stock: row.stock, topped: row.topped, status: row.status }
  editVisible.value = true
}
async function doUpdateProduct() {
  try {
    const res = await api.updateBook({ sellerId: store.userId, ...editForm.value })
    ElMessage.success(res.data.msg || '修改成功')
    editVisible.value = false
    loadMyProducts(); loadBooks()
  } catch (e) { ElMessage.error(e.response?.data?.msg || e.message) }
}
async function doDeleteProduct(row) {
  try {
    await ElMessageBox.confirm('确定删除「' + row.title + '」？', '提示', { type: 'warning' })
    const res = await api.deleteBook(store.userId, row.productId)
    ElMessage.success(res.data.msg || '删除成功')
    loadMyProducts(); loadBooks()
  } catch (e) { if (e !== 'cancel' && e !== 'close') ElMessage.error(e.response?.data?.msg || e.message) }
}
function bookRowClass({ row }) { return row.topped ? 'topped-row' : '' }
async function showTopRule() {
  try {
    const res = await api.topRule()
    ElMessageBox.alert(res.data.data, '置顶规则', { confirmButtonText: '知道了', type: 'info' })
  } catch (e) { ElMessage.error(e.message) }
}
async function doTopFromEdit() {
  if (editForm.value.topped) { ElMessage.warning('置顶付费后不可撤销、不可退款'); return }
  try {
    await ElMessageBox.confirm('支付 5 元将「' + editForm.value.title + '」置顶显示？费用不可退。', '付费置顶', { type: 'warning' })
    const res = await api.buyTop(store.userId, editForm.value.productId)
    ElMessage.success(res.data.msg || '置顶成功')
    editForm.value.topped = true
    loadMyProducts(); loadBooks(); refreshUser()
  } catch (e) { if (e !== 'cancel' && e !== 'close') ElMessage.error(e.response?.data?.msg || e.message) }
}
async function toggleStatus(row) {
  try {
    const next = row.status === 'ONSALE' ? 'OFFSHELF' : 'ONSALE'
    const res = await api.changeBookStatus(store.userId, row.productId, next)
    ElMessage.success(res.data.msg || '状态已更新')
    loadMyProducts(); loadBooks()
  } catch (e) { ElMessage.error(e.response?.data?.msg || e.message) }
}

async function doLogin() {
  try {
    const res = await api.login(authForm.value.username, authForm.value.password)
    if (!res.data.ok) { ElMessage.error(res.data.msg || '登录失败'); return }
    rememberPassword(authForm.value.username, authForm.value.password)
    store.setUser(res.data.data); ElMessage.success('登录成功，欢迎 ' + res.data.data.username)
    loginPopover.value = false; authForm.value = { username:'', password:'' }
  } catch (e) { ElMessage.error(e.response?.data?.msg || e.message) }
}
async function doRegister() {
  try {
    const username = authForm.value.username, password = authForm.value.password
    const res = await api.register(username, password)
    if (!res.data.ok) { ElMessage.error(res.data.msg || '注册失败'); return }
    ElMessage.success('注册成功，正在自动登录...'); loginPopover.value = false
    rememberPassword(username, password)
    const loginRes = await api.login(username, password)
    if (loginRes.data.ok) { store.setUser(loginRes.data.data); ElMessage.success('已自动登录') }
    authForm.value = { username:'', password:'' }
  } catch (e) { ElMessage.error(e.response?.data?.msg || e.message) }
}
// 切换账号后同步刷新余额（避免显示旧余额）
async function refreshUser() {
  if (!store.isLogin) return
  try {
    const res = await api.getUser(store.userId)
    if (res.data.ok) store.setUser(res.data.data)
  } catch (e) { /* 失效由 onMounted 校验处理 */ }
}
async function openSwitch() {
  switchVisible.value = true
  try { testAccounts.value = (await api.accounts()).data.data || [] }
  catch (e) { ElMessage.error('加载账号列表失败：' + e.message) }
}
async function switchTo(username) {
  try {
    const res = await api.login(username, getPassword(username))
    store.setUser(res.data.data)
    switchVisible.value = false
    ElMessage.success('已切换为 ' + res.data.data.username)
    cart.value = []; orders.value = []; soldOrders.value = []
    loadBooks(); loadOrders(); loadSoldOrders(); loadMyProducts()
  } catch (e) { ElMessage.error(e.response?.data?.msg || e.message) }
}
function walletType(t) { return { RECHARGE:'充值', PAY:'付款', INCOME:'出售收入', FEE:'手续费', TOP:'置顶费' }[t] || t }
async function openWallet() {
  walletVisible.value = true
  try { walletLogs.value = (await api.wallet(store.userId)).data.data || [] }
  catch (e) { ElMessage.error('加载明细失败：' + e.message) }
}
function openRecharge() { rechargeAmount.value = 100; rechargeVisible.value = true }
async function doRecharge() {
  try {
    const res = await api.recharge(store.userId, rechargeAmount.value)
    store.setUser(res.data.data)
    ElMessage.success('充值成功，当前余额 ¥' + res.data.data.balance)
    rechargeVisible.value = false
  } catch (e) { ElMessage.error(e.response?.data?.msg || e.message) }
}
function openPwd() { pwdForm.value = { oldPwd: '', newPwd: '' }; pwdVisible.value = true }
async function doChangePwd() {
  try {
    const res = await api.changePassword(store.userId, pwdForm.value.oldPwd, pwdForm.value.newPwd)
    ElMessage.success(res.data.msg || '修改成功')
    pwdVisible.value = false
  } catch (e) { ElMessage.error(e.response?.data?.msg || e.message) }
}
async function loadAdmin() {
  if (!store.isAdmin) return
  try {
    adminUsers.value = ((await api.adminUsers(store.userId)).data.data || [])
      .slice().sort((a, b) => a.userId - b.userId)
    adminProducts.value = ((await api.adminProducts(store.userId)).data.data || [])
      .slice().sort((a, b) => a.productId - b.productId)
    adminStats.value = (await api.getStats()).data.data || { totalSales: '0.00' }
  } catch (e) { ElMessage.error(e.message) }
}
async function doFreeze(row) {
  const frozen = row.status === 'FROZEN'
  try {
    const res = await api.freezeUser(store.userId, row.userId, frozen ? 'NORMAL' : 'FROZEN')
    ElMessage.success(res.data.msg || (frozen ? '已解冻' : '已冻结')); loadAdmin()
  } catch (e) { ElMessage.error(e.response?.data?.msg || e.message) }
}
async function doOffShelf(row) {
  try {
    const res = await api.adminOffShelf(store.userId, row.productId)
    ElMessage.success(res.data.msg || '已下架'); loadAdmin(); loadBooks()
  } catch (e) { ElMessage.error(e.response?.data?.msg || e.message) }
}

function logout() { store.logout(); cart.value = []; orders.value = []; ElMessage.success('已退出') }

onMounted(() => {
  loadBooks()
  // 校验本地登录态是否仍有效（数据库重建后旧账号会失效）
  if (store.isLogin) {
    api.getUser(store.userId).catch(() => {
      store.logout()
      ElMessage.warning('登录已失效，请重新登录')
    })
  }
})
</script>

<style scoped>
.header {
  display: flex; align-items: center; justify-content: space-between;
  background: linear-gradient(120deg, #1e3a8a, #2563eb 55%, #3b82f6);
  color: #fff; padding: 0 28px; box-shadow: 0 2px 12px rgba(30,58,138,.18);
}
.logo { font-size: 20px; font-weight: 700; display: flex; align-items: center; gap: 10px; }
.logo::before { content: '📚'; font-size: 22px; }
.user-area { display: flex; align-items: center; gap: 14px; }
.avatar-btn {
  display: inline-flex; align-items: center; justify-content: center;
  width: 38px; height: 38px; border-radius: 50%; background: rgba(255,255,255,.18);
  color: #fff; cursor: pointer; border: 1px solid rgba(255,255,255,.35);
}
.avatar-btn:hover { background: rgba(255,255,255,.3); }
:deep(.el-main) { max-width: 1160px; margin: 0 auto; width: 100%; padding: 24px 20px 40px; }
:deep(.el-tabs--border-card) { border-radius: 12px; overflow: hidden; box-shadow: 0 4px 20px rgba(0,0,0,.06); }
.price { color: #e11d48; font-weight: 700; font-size: 15px; margin-left: 8px; }
.fee-preview { background: #f8fafc; border: 1px solid #e2e8f0; border-radius: 6px; padding: 10px 14px; font-size: 13px; color: #475569; width: 100%; }
.fee-cost { color: #e11d48; }
.fee-income { color: #16a34a; }
.top-badge { display:inline-block; background:linear-gradient(90deg,#f59e0b,#f97316); color:#fff; font-size:11px; padding:1px 6px; border-radius:4px; margin-right:6px; }
:deep(.topped-row) { background: #fffbeb !important; }
:deep(.topped-row td:first-child) { box-shadow: inset 3px 0 0 #f59e0b; }
.orig-price { color: #94a3b8; text-decoration: line-through; font-size: 12px; }
.stat-card { display: inline-block; min-width: 180px; padding: 18px 22px; margin: 0 12px 12px 0; background: #fff; border: 1px solid #e2e8f0; border-radius: 12px; box-shadow: 0 2px 10px rgba(0,0,0,.04); }
.stat-card .label { font-size: 13px; color: #64748b; }
.stat-card .value { font-size: 24px; font-weight: 700; color: #2563eb; margin-top: 6px; }
.auth-title { font-size: 18px; font-weight: 700; color: #1e293b; margin-bottom: 4px; }
.auth-sub { font-size: 12px; color: #94a3b8; margin-bottom: 14px; }
.admin-hint { margin-top: 10px; padding: 7px 9px; background: #f1f5f9; border-radius: 6px; font-size: 12px; color: #475569; text-align: center; }
.auth-foot { display: flex; align-items: center; justify-content: space-between; margin-top: 14px; padding-top: 12px; border-top: 1px solid #f1f5f9; font-size: 12px; color: #64748b; }
.user-panel { text-align: center; }
.panel-name { font-size: 16px; font-weight: 700; color: #1e293b; }
.panel-role { font-size: 12px; color: #94a3b8; margin-top: 4px; }
.panel-actions { display: flex; flex-direction: column; gap: 8px; margin-top: 14px; text-align: left; }
.panel-actions :deep(.el-button) { width: 100%; margin-left: 0; }
</style>
