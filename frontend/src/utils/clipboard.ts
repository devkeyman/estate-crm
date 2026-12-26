/** navigator.clipboard.writeText 래퍼. 지원하지 않거나 거부되면 false. */
export async function copyText(value: string): Promise<boolean> {
  try {
    if (!navigator.clipboard?.writeText) return false
    await navigator.clipboard.writeText(value)
    return true
  } catch {
    return false
  }
}
