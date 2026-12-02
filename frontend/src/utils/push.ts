import { api } from '../api/client'

function decodeKey(value: string): Uint8Array<ArrayBuffer> {
  const padding = '='.repeat((4 - value.length % 4) % 4)
  const binary = atob((value + padding).replace(/-/g, '+').replace(/_/g, '/'))
  const bytes = new Uint8Array(new ArrayBuffer(binary.length))
  for (let index = 0; index < binary.length; index += 1) {
    bytes[index] = binary.charCodeAt(index)
  }
  return bytes
}

export function pushIsSupported(): boolean {
  return 'serviceWorker' in navigator && 'PushManager' in window && 'Notification' in window
}

export async function enablePush(): Promise<'enabled' | 'denied' | 'unsupported'> {
  if (!pushIsSupported()) {
    return 'unsupported'
  }
  const permission = await Notification.requestPermission()
  if (permission !== 'granted') {
    return 'denied'
  }

  const response = await fetch('/api/push/public-key', {
    credentials: 'same-origin',
    headers: { Accept: 'application/json' }
  })
  if (!response.ok) {
    throw new Error('无法读取推送配置')
  }
  const { publicKey } = await response.json() as { publicKey: string }
  if (!publicKey) {
    throw new Error('服务器尚未配置 VAPID 密钥')
  }

  const registration = await navigator.serviceWorker.ready
  const existing = await registration.pushManager.getSubscription()
  const subscription = existing ?? await registration.pushManager.subscribe({
    userVisibleOnly: true,
    applicationServerKey: decodeKey(publicKey)
  })
  await api.subscribePush(subscription.toJSON() as PushSubscriptionJSON)
  return 'enabled'
}
