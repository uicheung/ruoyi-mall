<template>
  <el-dialog :title="title" :model-value="modelValue" width="560px" append-to-body @update:model-value="v => emit('update:modelValue', v)">
    <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
      <el-form-item label="商品名称" prop="productName">
        <el-input v-model="form.productName" placeholder="请输入商品名称" />
      </el-form-item>
      <el-form-item label="副标题" prop="subTitle">
        <el-input v-model="form.subTitle" placeholder="请输入副标题" />
      </el-form-item>
      <el-form-item label="类目" prop="categoryId">
        <el-select v-model="form.categoryId" placeholder="请选择类目" style="width:100%">
          <el-option v-for="c in categories" :key="c.categoryId" :label="c.categoryName" :value="c.categoryId" />
        </el-select>
      </el-form-item>
      <el-form-item label="单价" prop="price">
        <el-input-number v-model="form.price" :min="0.01" :precision="2" :step="1" />
      </el-form-item>
      <el-form-item label="主图URL" prop="image">
        <el-input v-model="form.image" placeholder="请输入主图URL" />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-radio-group v-model="form.status">
          <el-radio label="0">上架</el-radio>
          <el-radio label="1">下架</el-radio>
        </el-radio-group>
        <div class="form-tip">新增商品强制下架，需后续手动上架</div>
      </el-form-item>
      <el-form-item label="描述" prop="description">
        <el-input v-model="form.description" type="textarea" :rows="3" placeholder="请输入商品描述" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button type="primary" @click="submit">确 定</el-button>
      <el-button @click="emit('update:modelValue', false)">取 消</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref } from 'vue'

const props = defineProps({
  modelValue: Boolean,
  form: { type: Object, default: () => ({}) },
  title: { type: String, default: '' },
  categories: { type: Array, default: () => [] }
})
const emit = defineEmits(['update:modelValue', 'submit'])
const formRef = ref()

const rules = {
  productName: [{ required: true, message: '请输入商品名称', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择类目', trigger: 'change' }],
  price: [{ required: true, message: '请输入单价', trigger: 'blur' }]
}

function submit() {
  formRef.value.validate(valid => { if (valid) emit('submit', props.form) })
}
</script>

<style scoped>
.form-tip { font-size: 12px; color: #909399; margin-top: 4px; }
</style>
