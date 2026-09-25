<template>
  <el-container style="height: 100vh;">
    <el-aside width="200px" style="background: #304156;">
      <div class="logo" style="color: #fff; font-size: 18px; text-align: center; padding: 20px;">
        政务大厅设备管理系统
      </div>
      <el-menu :default-active="activeMenu" class="el-menu-vertical-demo" background-color="#304156" text-color="#bfcbd9" active-text-color="#409EFF" @select="handleMenuSelect">
        <el-menu-item index="/device">
          <el-icon><Monitor /></el-icon>
          <span>设备管理</span>
        </el-menu-item>
        <el-menu-item index="/window-group">
          <el-icon><Grid /></el-icon>
          <span>窗口分组</span>
        </el-menu-item>
        <el-menu-item index="/business-tag">
          <el-icon><PriceTag /></el-icon>
          <span>业务标签</span>
        </el-menu-item>
        <el-menu-item index="/change-log">
          <el-icon><Document /></el-icon>
          <span>变更台账</span>
        </el-menu-item>
        <el-menu-item index="/emergency-event">
          <el-icon><AlarmClock /></el-icon>
          <span>应急事件</span>
        </el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header style="background: #fff; border-bottom: 1px solid #eee;">
        <h2 style="margin: 0; color: #333;">政务大厅自助填表机窗口分组备注归档系统</h2>
      </el-header>
      <el-main>
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Monitor, Grid, PriceTag, Document, AlarmClock } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()

const activeMenu = computed(() => route.path)

const handleMenuSelect = (index) => {
  router.push(index)
}
</script>

<style>
body {
  margin: 0;
  padding: 0;
}
</style>