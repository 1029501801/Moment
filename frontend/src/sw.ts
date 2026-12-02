/// <reference lib="webworker" />

import { clientsClaim } from 'workbox-core'
import { cleanupOutdatedCaches, precacheAndRoute } from 'workbox-precaching'

declare let self: ServiceWorkerGlobalScope

clientsClaim()
cleanupOutdatedCaches()
precacheAndRoute(self.__WB_MANIFEST)

self.addEventListener('fetch', event => {
  if (event.request.mode !== 'navigate') {
    return
  }
  event.respondWith(
    fetch(event.request).catch(async () => {
      return await caches.match('/index.html') ?? await caches.match('/')
        ?? new Response('Moment 暂时离线', {
          status: 503,
          headers: { 'Content-Type': 'text/plain; charset=utf-8' }
        })
    })
  )
})

self.addEventListener('push', event => {
  let payload: { title?: string; body?: string; url?: string } = {}
  try {
    payload = event.data?.json() ?? {}
  } catch {
    payload = { body: event.data?.text() }
  }
  const title = payload.title || '计划开始'
  const body = payload.body || '当前执行时段已经开始了。'
  event.waitUntil(self.registration.showNotification(title, {
    body,
    icon: '/icon.svg',
    badge: '/icon.svg',
    data: { url: payload.url || '/' },
    tag: 'moment-time-block',
    silent: false
  }))
})

self.addEventListener('notificationclick', event => {
  event.notification.close()
  const target = new URL(event.notification.data?.url || '/', self.location.origin).href
  event.waitUntil((async () => {
    const windows = await self.clients.matchAll({ type: 'window', includeUncontrolled: true })
    for (const client of windows) {
      if ('focus' in client) {
        await client.focus()
        if ('navigate' in client) {
          await client.navigate(target)
        }
        return
      }
    }
    await self.clients.openWindow(target)
  })())
})
