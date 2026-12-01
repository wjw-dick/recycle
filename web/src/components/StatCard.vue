<template>
  <div class="stat-card" :class="tone">
    <div class="top">
      <span class="label">{{ label }}</span>
      <div class="icon">
        <el-icon><component :is="icon" /></el-icon>
      </div>
    </div>
    <div class="value">
      {{ value }}<small v-if="unit">{{ unit }}</small>
    </div>
    <div class="foot">
      <slot>
        <span>{{ hint }}</span>
      </slot>
    </div>
  </div>
</template>

<script setup lang="ts">
withDefaults(
  defineProps<{
    label: string
    value: string | number
    unit?: string
    icon?: string
    tone?: 'accent' | 'blue' | 'amber' | 'violet' | ''
    hint?: string
  }>(),
  { unit: '', icon: 'DataLine', tone: '', hint: '' }
)
</script>
