import { computed, reactive, ref } from 'vue'

import { useToastStore } from '@/stores/toast'

// 아이디, 닉네임 [중복 확인] 상태.
// request(value) 는 사용 가능하면 true 를 돌려주는 API 함수, messages 는 결과 문구.
// 확인한 뒤 값을 바꾸면 reset() 으로 다시 확인하게 한다.
// reactive 로 돌려주므로 화면에서 .value 없이 check.result, check.checking 처럼 쓴다.
export function useDuplicateCheck(request, messages) {
  const toast = useToastStore()
  const checkedValue = ref(null) // 사용 가능으로 확인된 값
  const result = ref(null) // null(확인 전), 'available', 'taken'
  const checking = ref(false)
  let seq = 0 // 응답이 오기 전에 값이 바뀌면 그 응답은 버린다

  async function check(value) {
    if (checking.value) return
    const mySeq = ++seq
    checking.value = true
    try {
      const available = await request(value)
      if (mySeq !== seq) return
      checkedValue.value = available ? value : null
      result.value = available ? 'available' : 'taken'
    } catch (e) {
      if (mySeq === seq) toast.show(e.message, 'error')
    } finally {
      checking.value = false
    }
  }

  function reset() {
    seq++
    checkedValue.value = null
    result.value = null
  }

  // 지금 칸에 있는 값이 확인을 마친 값인지
  function isChecked(value) {
    return checkedValue.value === value
  }

  const message = computed(() => (result.value ? messages[result.value] : ''))

  // 제출할 때 쓰는 오류 문구. 확인을 마쳤으면 '', 이미 사용 중이면 그 문구, 아직이면 messages.required
  function submitError(value) {
    if (isChecked(value)) return ''
    return result.value === 'taken' ? messages.taken : messages.required
  }

  return reactive({ result, checking, message, check, reset, isChecked, submitError })
}