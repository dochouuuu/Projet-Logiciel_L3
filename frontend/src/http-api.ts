import axios from 'axios'

export interface Image {
  id: number
  name: string
  type?: string
  Keywords?: string[]
}

export async function fetchImages(): Promise<Image[]> {
  const response = await axios.get('/images')
  return response.data
}

export async function uploadImage(file: File) {
  const formData = new FormData()
  formData.append('file', file)
  await axios.post('/images', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}