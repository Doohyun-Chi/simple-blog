import { Checkbox } from 'design-system'

interface MinePostsToggleProps {
  mine: boolean
  onToggle: (mine: boolean) => void
}

/** 내 글만 in the bar of the post list: checked, only the signed-in visitor's own posts are listed, whatever their status. */
export function MinePostsToggle({ mine, onToggle }: MinePostsToggleProps) {
  return <Checkbox name="mine-posts" label="내 글만" checked={mine} onChange={(event) => onToggle(event.target.checked)} />
}
