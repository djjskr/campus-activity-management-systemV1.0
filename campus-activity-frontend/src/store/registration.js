import { defineStore } from 'pinia'
import { getMyRegistrations } from '@/api/profile'
import { cancelRegistration as cancelRegistrationApi } from '@/api/registration'

export const useRegistrationStore = defineStore('registration', {
  state: () => ({
    records: [],
    total: 0,
    page: 1,
    size: 10,
    loading: false,
    lastStatus: ''
  }),
  actions: {
    async fetchRegistrations({ page = 1, size = 10, status = '' } = {}) {
      this.loading = true
      try {
        const data = await getMyRegistrations({ page, size, status })
        this.records = data.records || []
        this.total = data.total || 0
        this.page = page
        this.size = size
        this.lastStatus = status
        return data
      } finally {
        this.loading = false
      }
    },
    async cancelRegistration(registrationId) {
      await cancelRegistrationApi(registrationId)
      await this.fetchRegistrations({ page: this.page, size: this.size, status: this.lastStatus })
    },
    findById(registrationId) {
      return this.records.find((record) => record.id === registrationId)
    }
  }
})
