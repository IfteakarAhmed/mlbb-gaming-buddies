import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { useMe } from './useMe'

export function AccountPage() {
  const me = useMe()
  if (!me.data) return null
  return (
    <section className="space-y-4">
      <h1 className="text-2xl font-semibold">Account</h1>
      <Card>
        <CardHeader>
          <CardTitle>{me.data.name}</CardTitle>
        </CardHeader>
        <CardContent className="space-y-1">
          <p>{me.data.email}</p>
          <p className="text-muted-foreground">Roles: {me.data.roles.join(', ')}</p>
        </CardContent>
      </Card>
    </section>
  )
}
