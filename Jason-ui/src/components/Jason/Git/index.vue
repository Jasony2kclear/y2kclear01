<template>
  <div>
    <svg-icon icon-class="github" @click="goto" />
  </div>
</template>

<script setup>
const url = ref('https://github.com/Jasony2kclear/y2kclear01');

function goto() {
  window.open(url.value)
}
</script>
