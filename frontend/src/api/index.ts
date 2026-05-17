import JSONBig from 'json-bigint'

const API_BASE = '/api'

const JSONbigString = JSONBig({ storeAsString: true })

interface ApiResponse<T> {
  code: number
  msg: string
  data: T
}

class ApiClient {
  private getHeaders(includeContentType: boolean = true): HeadersInit {
    const headers: HeadersInit = {}
    const token = localStorage.getItem('token')
    if (token) {
      headers['Authorization'] = token
    }
    if (includeContentType) {
      headers['Content-Type'] = 'application/json'
    }
    return headers
  }

  async request<T>(
    method: string,
    endpoint: string,
    body?: unknown,
    options: RequestInit = {}
  ): Promise<T> {
    const url = `${API_BASE}${endpoint}`

    const isFormData = body instanceof FormData
    const headers = this.getHeaders(!isFormData)

    const config: RequestInit = {
      method,
      headers,
      ...options
    }

    if (body && method !== 'GET') {
      if (isFormData) {
        config.body = body
      } else {
        config.body = JSON.stringify(body)
      }
    }

    const response = await fetch(url, config)

    if (!response.ok) {
      if (response.status === 401) {
        localStorage.removeItem('token')
        window.location.href = '/login'
      }
      throw new Error(`API Error: ${response.status}`)
    }

    const result: ApiResponse<T> = JSONbigString.parse(await response.text())

    if (result.code !== 0) {
      throw new Error(result.msg || 'Request failed')
    }

    return result.data
  }

  get<T>(endpoint: string, options?: RequestInit) {
    return this.request<T>('GET', endpoint, undefined, options)
  }

  post<T>(endpoint: string, body: unknown, options?: RequestInit) {
    return this.request<T>('POST', endpoint, body, options)
  }

  put<T>(endpoint: string, body: unknown, options?: RequestInit) {
    return this.request<T>('PUT', endpoint, body, options)
  }

  delete<T>(endpoint: string, options?: RequestInit) {
    return this.request<T>('DELETE', endpoint, undefined, options)
  }
}

export const api = new ApiClient()
