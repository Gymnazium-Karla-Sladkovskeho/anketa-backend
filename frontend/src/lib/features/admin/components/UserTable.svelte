<script lang="ts">
  import EllipsisIcon from '@lucide/svelte/icons/ellipsis';
  import { Badge } from '$lib/core/ui/badge';
  import { Button } from '$lib/core/ui/button';
  import * as Card from '$lib/core/ui/card';
  import * as DropdownMenu from '$lib/core/ui/dropdown-menu';
  import * as Table from '$lib/core/ui/table';
  import { m } from '$lib/paraglide/messages';
  import { fullName, type User, type UserKind } from '../model/user';

  let {
    kind,
    users,
    onedit,
    onreset,
    ondelete
  }: {
    kind: UserKind;
    users: User[];
    onedit: (user: User) => void;
    onreset: (user: User) => void;
    ondelete: (user: User) => void;
  } = $props();

  /** Second line under the name on phones, where the other columns are hidden. */
  const detail = (user: User) =>
    [user.username, 'class' in user ? user.class : null].filter(Boolean).join(' · ');
</script>

<Card.Root class="py-0">
  <!-- Fixed layout: column widths must not depend on the language or on the rows shown. -->
  <Table.Root class="sm:table-fixed">
    <Table.Header class="max-sm:sr-only">
      <Table.Row>
        <Table.Head class="px-4">{m.admin_full_name()}</Table.Head>
        <Table.Head class="w-[30%] max-sm:hidden">{m.admin_username()}</Table.Head>
        <Table.Head class="w-[22%] max-sm:hidden">
          {kind === 'student' ? m.admin_class() : m.admin_status()}
        </Table.Head>
        <Table.Head class="w-14"><span class="sr-only">{m.admin_more_actions()}</span></Table.Head>
      </Table.Row>
    </Table.Header>
    <Table.Body>
      {#each users as user (user.id)}
        {@const inactive = 'active' in user && !user.active}
        <Table.Row>
          <Table.Cell class="px-4 font-medium wrap-anywhere whitespace-normal">
            {fullName(user)}
            <div class="font-normal text-muted-foreground sm:hidden">
              {detail(user)}
              {#if inactive}· {m.admin_inactive()}{/if}
            </div>
          </Table.Cell>
          <Table.Cell class="wrap-anywhere whitespace-normal max-sm:hidden">
            {user.username}
          </Table.Cell>
          <Table.Cell class="max-sm:hidden">
            {#if 'active' in user}
              <Badge variant={inactive ? 'outline' : 'secondary'}>
                {inactive ? m.admin_inactive() : m.admin_active_short()}
              </Badge>
            {:else}
              <Badge variant="secondary" class="max-w-full shrink" title={user.class}>
                <span class="truncate">{user.class}</span>
              </Badge>
            {/if}
          </Table.Cell>
          <Table.Cell class="w-14 pr-3 text-right">
            <DropdownMenu.Root>
              <DropdownMenu.Trigger>
                {#snippet child({ props })}
                  <Button
                    {...props}
                    variant="ghost"
                    size="icon"
                    aria-label={`${m.admin_more_actions()}: ${fullName(user)}`}
                  >
                    <EllipsisIcon />
                  </Button>
                {/snippet}
              </DropdownMenu.Trigger>
              <DropdownMenu.Content align="end" class="w-44">
                <DropdownMenu.Item onSelect={() => onedit(user)}>
                  {m.admin_edit()}
                </DropdownMenu.Item>
                <DropdownMenu.Item onSelect={() => onreset(user)}>
                  {m.admin_reset()}
                </DropdownMenu.Item>
                <DropdownMenu.Separator />
                <DropdownMenu.Item variant="destructive" onSelect={() => ondelete(user)}>
                  {m.admin_delete()}
                </DropdownMenu.Item>
              </DropdownMenu.Content>
            </DropdownMenu.Root>
          </Table.Cell>
        </Table.Row>
      {:else}
        <Table.Row>
          <Table.Cell colspan={4} class="py-12 text-center text-muted-foreground">
            {m.admin_empty()}
          </Table.Cell>
        </Table.Row>
      {/each}
    </Table.Body>
  </Table.Root>
</Card.Root>
