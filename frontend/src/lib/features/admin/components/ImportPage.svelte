<script lang="ts">
  import UploadIcon from '@lucide/svelte/icons/upload';
  import { PageHeader } from '$lib/core/ui';
  import { Button } from '$lib/core/ui/button';
  import * as Card from '$lib/core/ui/card';
  import * as Field from '$lib/core/ui/field';
  import { Input } from '$lib/core/ui/input';
  import { m } from '$lib/paraglide/messages';
</script>

<PageHeader
  title={m.import_title()}
  hint={m.import_hint()}
  back={{ href: '/admin/users', label: m.import_back() }}
/>

<!-- Interface only: the backend has no import endpoint yet, so nothing is sent. -->
<Card.Root>
  <Card.Content class="gap-4">
    <Field.Field>
      <Field.Label for="students-file">{m.import_file()}</Field.Label>
      <Input id="students-file" type="file" accept=".csv,text/csv" />
    </Field.Field>
    <p class="text-sm text-muted-foreground">{m.import_preview()}</p>
    <Button class="self-start max-sm:w-full" disabled>
      <UploadIcon />
      {m.import_submit()}
    </Button>
  </Card.Content>
</Card.Root>
