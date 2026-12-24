export type PostType = 'GENERAL' | 'EVENT' | 'VISUAL' | 'QUESTION' | 'LINK'
export type PostCategory = 'FUNNY' | 'SERIOUS' | 'CASUAL' | 'SMALL' | 'PROVOCATIVE' | 'BIG' | '____'
export type VoteType = 'UP' | 'DOWN' | 'PUSH' | 'NSFW'
export type FeedSort = 'recent' | 'vote' | 'discussed' | 'saved' | 'following' | 'rising' | 'quality' | 'myposts'

export interface User {
  id: number
  username: string
  email?: string
  location?: string
  country?: string
  longitude?: number
  latitude?: number
  userType: string
  avatarPath?: string
  dateOfBirth?: string
  notificationCount: number
  pushAvailable: number
  createdAt?: string
  followerCount?: number
  followingCount?: number
  postCount?: number
  following?: boolean
  muted?: boolean
  blocked?: boolean
  connectionStatus?: 'NONE' | 'PENDING_OUT' | 'PENDING_IN' | 'CONNECTED'
  connectionCount?: number
  emailVerified?: boolean
  onboardingComplete?: boolean
  nearbyAlerts?: boolean
  nearbyRadiusKm?: number
}

export interface VoteState {
  upVote: boolean
  downVote: boolean
  pushed: boolean
  reportedNsfw: boolean
}

export interface Post {
  id: number
  title?: string
  body?: string
  tags: string[]
  type: PostType
  category: PostCategory
  userInputCategory?: string
  longitude?: number
  latitude?: number
  location?: string
  country?: string
  imagePath?: string
  anonymous: boolean
  nsfw: boolean
  toField?: string
  fromField?: string
  eventDate?: string
  voteCount: number
  commentsCount: number
  savedCount: number
  pushCount: number
  createdAt: string
  authorId?: number
  username: string
  avatarPath?: string
  saved: boolean
  following: boolean
  notificationsEnabled: boolean
  voteState: VoteState
  hidden?: boolean
  acceptedCommentId?: number
  rsvpCount?: number
  rsvped?: boolean
  reminder?: boolean
  viewCount?: number
  pinnedCommentId?: number
  poll?: boolean
}

export interface Reply {
  id: number
  commentId: number
  content: string
  username: string
  likeCount: number
  createdAt: string
}

export interface Comment {
  id: number
  postId: number
  content: string
  username: string
  likeCount: number
  createdAt: string
  accepted?: boolean
  pinned?: boolean
  updatedAt?: string
  replies: Reply[]
}

export interface SavedView {
  id: number
  name: string
  queryString: string
  createdAt: string
}

export interface CityFollow {
  location: string
  country: string
}

export interface DraftPayload {
  payload: string
  updatedAt: string
}

export interface ReportItem {
  postId: number
  title?: string
  username: string
  reason?: string
  reportedAt: string
  hidden: boolean
  nsfw: boolean
}

export interface ModerationActionItem {
  id: number
  postId: number
  title?: string
  adminUsername: string
  action: string
  reason?: string
  createdAt: string
}

export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface ConnectionRequest {
  id: number
  username: string
  avatarPath?: string
  location?: string
  country?: string
  createdAt: string
}

export interface Conversation {
  id: number
  username: string
  avatarPath?: string
  lastMessage?: string
  updatedAt: string
  unreadCount: number
}

export interface DirectMessage {
  id: number
  conversationId: number
  senderUsername: string
  body: string
  createdAt: string
  readAt?: string
  attachmentPath?: string
  replyToId?: number
}

export interface NotificationItem {
  id: number
  type: string
  status: string
  message?: string
  postId?: number
  actorId?: number
  actorUsername?: string
  createdAt: string
}

export interface MapPoint {
  postId: number
  title?: string
  type: PostType
  latitude: number
  longitude: number
  location?: string
  country?: string
}

export interface HeatPoint {
  country: string
  count: number
}

export interface TagCount {
  tag: string
  count: number
}

export interface PeoplePoint {
  location: string
  country: string
  latitude: number
  longitude: number
  count: number
  members: string[]
}

export interface Happening {
  today: Post[]
  weekend: Post[]
}

export interface SearchResult {
  posts: Post[]
  people: User[]
  places: { kind: string; title: string; subtitle?: string; location?: string }[]
  tags: TagCount[]
}

export interface PollOption {
  id: number
  label: string
  votes: number
  voted: boolean
}

export interface Poll {
  postId: number
  options: PollOption[]
  totalVotes: number
}

export interface CollectionItem {
  id: number
  name: string
  postCount: number
  createdAt: string
}

export interface PlaceDetails {
  location: string
  country?: string
  latitude?: number
  longitude?: number
  summary: string
  directionsUrl: string
  mapsUrl: string
  memberCount: number
  postCount: number
}

export interface CityGroup {
  location: string
  country: string
  memberCount: number
  postCount: number
  members: User[]
  posts: Post[]
}

export interface Insights {
  postId: number
  views: number
  rsvps: number
  comments: number
  votes: number
  saves: number
}

export interface Recap {
  posts: number
  comments: number
  rsvps: number
  newFollowers: number
  topPosts: Post[]
}

export interface MailboxItem {
  recipient: string
  subject: string
  body: string
  token?: string
  createdAt: string
}

export interface AiAssist {
  title?: string
  body?: string
  tags?: string[]
  summary?: string
  source?: string
}

export interface DatabaseTable {
  name: string
  rowCount: number
  rowEstimate: number
}

export interface DatabaseTablePage {
  name: string
  columns: string[]
  rows: Record<string, string | null>[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export const POST_TYPES: PostType[] = ['GENERAL', 'EVENT', 'VISUAL', 'QUESTION', 'LINK']
export const POST_CATEGORIES: PostCategory[] = ['BIG', 'FUNNY', 'CASUAL', 'SERIOUS', 'SMALL', 'PROVOCATIVE', '____']
export const FEED_SORTS: { value: FeedSort; label: string }[] = [
  { value: 'recent', label: 'Recent' },
  { value: 'vote', label: 'Vote' },
  { value: 'discussed', label: 'Discussed' },
  { value: 'saved', label: 'Saved' },
  { value: 'following', label: 'Following' },
  { value: 'rising', label: 'Rising' },
  { value: 'quality', label: 'Quality' },
  { value: 'myposts', label: 'My Posts' },
]
